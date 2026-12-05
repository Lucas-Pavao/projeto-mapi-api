package com.projeto.mapi.service.ckanvivo;

import com.projeto.mapi.config.CkanVivoProperties;
import com.projeto.mapi.exception.SourceUnavailableException;
import com.projeto.mapi.repository.ckanvivo.CkanLiveSnapshotRepository;
import com.projeto.mapi.repository.ckanvivo.CkanLiveSnapshotRepository.Snapshot;
import com.projeto.mapi.service.ckanvivo.impl.CkanVivoArchiveServiceImpl;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CkanVivoArchiveServiceImplTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-05T15:00:00Z"), ZoneOffset.UTC);

    private CkanVivoProperties props(String... ids) {
        CkanVivoProperties p = new CkanVivoProperties();
        p.setResources(List.of(ids));
        return p;
    }

    @Test
    void gravaComHashELinhasEContaNovoERepetido() {
        CkanVivoClient client = mock(CkanVivoClient.class);
        CkanLiveSnapshotRepository repo = mock(CkanLiveSnapshotRepository.class);
        byte[] csv = "\"a\";\"b\"\n\"1\";\"2\"\n".getBytes(StandardCharsets.UTF_8);
        when(client.fetch("r1")).thenReturn(new CkanVivoClient.Download("r1", "SEDEC", "2026-03-04T11:12:34", csv));
        when(client.fetch("r2")).thenReturn(new CkanVivoClient.Download("r2", "156", null, csv));
        when(repo.upsert(any())).thenReturn(true, false);

        CkanVivoArchiveService.Result r = new CkanVivoArchiveServiceImpl(client, repo, props("r1", "r2"), clock).collect();

        assertThat(r).isEqualTo(new CkanVivoArchiveService.Result(1, 1, 0));
        ArgumentCaptor<Snapshot> cap = ArgumentCaptor.forClass(Snapshot.class);
        verify(repo, times(2)).upsert(cap.capture());
        Snapshot s = cap.getAllValues().get(0);
        assertThat(s.sha256()).hasSize(64);
        assertThat(s.lineCount()).isEqualTo(2);
        assertThat(s.seenAt()).isEqualTo(clock.instant());
        assertThat(s.ckanLastModified()).isEqualTo("2026-03-04T11:12:34");
    }

    @Test
    void falhaDeUmRecursoNaoParaOsOutros() {
        CkanVivoClient client = mock(CkanVivoClient.class);
        CkanLiveSnapshotRepository repo = mock(CkanLiveSnapshotRepository.class);
        when(client.fetch("r1")).thenThrow(new SourceUnavailableException("fora"));
        when(client.fetch("r2")).thenReturn(new CkanVivoClient.Download("r2", "156", null, new byte[]{'x'}));
        when(repo.upsert(any())).thenReturn(true);

        CkanVivoArchiveService.Result r = new CkanVivoArchiveServiceImpl(client, repo, props("r1", "r2"), clock).collect();

        assertThat(r).isEqualTo(new CkanVivoArchiveService.Result(1, 0, 1));
    }
}
