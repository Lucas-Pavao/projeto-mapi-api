package com.projeto.mapi.service.ckanvivo.impl;

import com.projeto.mapi.config.CkanVivoProperties;
import com.projeto.mapi.repository.ckanvivo.CkanLiveSnapshotRepository;
import com.projeto.mapi.repository.ckanvivo.CkanLiveSnapshotRepository.Snapshot;
import com.projeto.mapi.service.ckanvivo.CkanVivoArchiveService;
import com.projeto.mapi.service.ckanvivo.CkanVivoClient;
import com.projeto.mapi.service.ingestion.Hashing;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;

/**
 * A cada 15 min baixa os feeds "Dados Vivos" do CKAN do Recife e guarda o conteúdo quando ele muda (onda 18, V54). Base dos
 * rótulos com hora de 2027, se o portal voltar a atualizar. Não entra em modelo nem em tela.
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class CkanVivoArchiveServiceImpl implements CkanVivoArchiveService {

    private final CkanVivoClient client;
    private final CkanLiveSnapshotRepository repo;
    private final CkanVivoProperties props;
    private final Clock clock;

    @Scheduled(fixedRateString = "${mapi.ckan-vivo.fixed-rate-ms:900000}",
            initialDelayString = "${mapi.ckan-vivo.initial-delay-ms:120000}")
    public void scheduled() {
        if (!props.isEnabled()) return;
        try {
            Result r = collect();
            if (r.novos() > 0 || r.falhas() > 0) {
                log.info("CKAN dados vivos: {} conteúdo(s) novo(s), {} repetido(s), {} falha(s)", r.novos(), r.repetidos(), r.falhas());
            }
        } catch (Exception e) {
            log.warn("CKAN dados vivos: rodada falhou: {}", e.toString());
        }
    }

    @Override
    public Result collect() {
        Instant now = clock.instant();
        int novos = 0, repetidos = 0, falhas = 0;
        for (String id : props.getResources()) {
            try {
                CkanVivoClient.Download d = client.fetch(id);
                boolean novo = repo.upsert(new Snapshot(id, Hashing.sha256(d.bytes()), d.name(), now, d.bytes().length,
                        lines(d.bytes()), d.lastModified(), d.bytes()));
                if (novo) novos++; else repetidos++;
            } catch (Exception e) {
                falhas++;
                log.warn("CKAN dados vivos {}: {}", id, e.toString());
            }
        }
        return new Result(novos, repetidos, falhas);
    }

    static int lines(byte[] b) {
        int n = 0;
        for (byte x : b) if (x == '\n') n++;
        return (b.length > 0 && b[b.length - 1] != '\n') ? n + 1 : n;
    }
}
