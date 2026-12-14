#!/usr/bin/env bash
# Vigia do host da pilha MAPI (onda 21, docs/estudos/chuva-acumulada/HOST-2027.md).
#
# Roda a cada 5 min pelo timer do systemd (mapi-vigia.timer). Faz três checagens e só avisa ou religa contêiner;
# nunca apaga nada:
#   1. disco: uso de / e da pasta do Docker >= MAPI_VIGIA_DISCO_PCT (padrão 90%) -> aviso;
#   2. contêineres (mapi-db, mapi-api, mapi-ai): parado -> "docker start"; "unhealthy" em 2 rodadas seguidas ->
#      "docker restart". O "restart: unless-stopped" do compose cobre a queda do processo, mas não o contêiner
#      que fica de pé e doente;
#   3. feed ao vivo: mais de MAPI_VIGIA_FEED_MIN (padrão 60) minutos sem execução da coleta CEMADEN que trouxe
#      leitura nova -> aviso. Consulta só de leitura no banco.
#
# Aviso: linha no journal (tag mapi-vigia) e, se MAPI_VIGIA_AVISO_URL estiver definido, um POST de texto nele
# (ex.: um tópico do ntfy). O mesmo aviso só se repete depois de MAPI_VIGIA_REPETIR_MIN (padrão 360) minutos; quando o
# problema some, sai um aviso de "normalizado".
# No notebook: MAPI_VIGIA_DESKTOP=1 mostra o aviso na área de trabalho (notify-send), sem nada sair da máquina.
# Vigia de fora: se MAPI_VIGIA_PING_URL estiver definido, um GET nele quando tudo está bem (ex.: healthchecks.io). É o
# que avisa quando o host inteiro está desligado, porque aí este script não roda.
#
# Manutenção: com o arquivo "$MAPI_VIGIA_ESTADO/pausa" presente, o vigia não religa nada (só avisa).
# Ensaio: MAPI_VIGIA_DRY=1 diz o que faria e não religa nada.
# Teste: scripts/host/testar-vigia.sh (sem Docker, com dublês).
set -uo pipefail

ESTADO=${MAPI_VIGIA_ESTADO:-/var/lib/mapi-vigia}
DISCO_PCT=${MAPI_VIGIA_DISCO_PCT:-90}
FEED_MIN=${MAPI_VIGIA_FEED_MIN:-60}
REPETIR_MIN=${MAPI_VIGIA_REPETIR_MIN:-360}
CONTEINERES=${MAPI_VIGIA_CONTEINERES:-"mapi-db mapi-api mapi-ai"}
CONTEINER_BANCO=${MAPI_VIGIA_CONTEINER_BANCO:-mapi-db}
AVISO_URL=${MAPI_VIGIA_AVISO_URL:-}
PING_URL=${MAPI_VIGIA_PING_URL:-}
DESKTOP=${MAPI_VIGIA_DESKTOP:-0}
DRY=${MAPI_VIGIA_DRY:-0}
DOCKER=${MAPI_VIGIA_DOCKER:-docker}
DISCOS=${MAPI_VIGIA_DISCOS:-}

mkdir -p "$ESTADO"
problemas=0

log() {
    echo "mapi-vigia: $*"
    if command -v logger >/dev/null 2>&1; then logger -t mapi-vigia -- "$*"; fi
}

enviar() {
    if [ "$DESKTOP" = "1" ] && command -v notify-send >/dev/null 2>&1; then
        notify-send -u critical -a mapi-vigia "MAPI vigia" "$1" >/dev/null 2>&1 || log "falha no notify-send"
    fi
    [ -n "$AVISO_URL" ] || return 0
    curl -fsS -m 15 --retry 2 -H "Title: MAPI vigia ($(hostname))" -d "$1" "$AVISO_URL" >/dev/null \
        || log "falha ao enviar aviso para MAPI_VIGIA_AVISO_URL"
}

# avisar <chave> <mensagem>: avisa uma vez por episódio e repete a cada REPETIR_MIN minutos.
avisar() {
    local f="$ESTADO/aviso-$1"
    problemas=$((problemas + 1))
    if [ -f "$f" ] && [ -z "$(find "$f" -mmin +"$REPETIR_MIN" 2>/dev/null)" ]; then
        return 0
    fi
    log "AVISO $1: $2"
    enviar "$2"
    touch "$f"
}

# normalizar <chave> <mensagem>: fecha o episódio, se havia um aberto.
normalizar() {
    local f="$ESTADO/aviso-$1"
    if [ -f "$f" ]; then
        rm -f "$f"
        log "NORMALIZADO $1: $2"
        enviar "Normalizado: $2"
    fi
}

religar() {
    if [ "$DRY" = "1" ]; then log "ensaio: faria '$DOCKER $1 $2'"; return 0; fi
    if [ -f "$ESTADO/pausa" ]; then log "pausa ligada: não roda '$DOCKER $1 $2'"; return 0; fi
    "$DOCKER" "$1" "$2" >/dev/null 2>&1 && log "rodou '$DOCKER $1 $2'" || log "falhou '$DOCKER $1 $2'"
}

# 1. Disco
if [ -z "$DISCOS" ]; then
    DISCOS="/ $("$DOCKER" info -f '{{.DockerRootDir}}' 2>/dev/null || true)"
fi
vistos=" "
for d in $(printf '%s\n' $DISCOS | sort -u); do
    [ -e "$d" ] || continue
    dev=$(df --output=source "$d" 2>/dev/null | tail -1)
    case "$vistos" in *" $dev "*) continue ;; esac   # mesma partição já checada
    vistos="$vistos$dev "
    pct=$(df --output=pcent "$d" 2>/dev/null | tail -1 | tr -dc '0-9')
    chave="disco$(echo "$d" | tr '/' '_')"
    if [ -n "$pct" ] && [ "$pct" -ge "$DISCO_PCT" ]; then
        avisar "$chave" "Disco $d com $pct% em uso (limite $DISCO_PCT%). Com o disco cheio a coleta falha (15/11 e 30/11/2026)."
    else
        normalizar "$chave" "disco $d com ${pct:-?}% em uso"
    fi
done

# 2. Contêineres
for c in $CONTEINERES; do
    st=$("$DOCKER" inspect -f '{{.State.Status}} {{if .State.Health}}{{.State.Health.Status}}{{else}}none{{end}}' "$c" 2>/dev/null) \
        || st="ausente -"
    status=${st%% *}
    saude=${st##* }
    doente="$ESTADO/doente-$c"
    case "$status" in
        running)
            if [ "$saude" = "unhealthy" ]; then
                if [ -f "$doente" ]; then
                    avisar "conteiner-$c" "Contêiner $c doente (unhealthy) em 2 checagens seguidas: reiniciando."
                    religar restart "$c"
                    rm -f "$doente"
                else
                    touch "$doente"
                    problemas=$((problemas + 1))
                    log "contêiner $c unhealthy; reinicia se continuar na próxima checagem"
                fi
            else
                rm -f "$doente"
                normalizar "conteiner-$c" "contêiner $c de pé ($saude)"
            fi
            ;;
        restarting)
            avisar "conteiner-$c" "Contêiner $c reiniciando sem parar (o Docker já tenta religar). Veja 'docker logs $c'."
            ;;
        ausente)
            avisar "conteiner-$c" "Contêiner $c não existe. Suba a pilha com o compose (scripts/implantar.sh)."
            ;;
        *)
            avisar "conteiner-$c" "Contêiner $c parado (estado $status): religando."
            religar start "$c"
            ;;
    esac
done

# 3. Feed ao vivo
sql="SELECT coalesce(floor(extract(epoch FROM now() - max(finished_at)) / 60), 99999)::int
     FROM ingestion_run
     WHERE source = 'CEMADEN' AND kind = 'LIVE' AND raw_inserted > 0 AND finished_at > now() - interval '7 days'"
idade=$("$DOCKER" exec -e PGOPTIONS='-c default_transaction_read_only=on' "$CONTEINER_BANCO" \
    psql -U mapi_user -d mapi_db -Atc "$sql" 2>/dev/null | tr -dc '0-9')
if [ -z "$idade" ]; then
    avisar "feed" "Não deu para medir o feed ao vivo: o banco ($CONTEINER_BANCO) não respondeu."
elif [ "$idade" -gt "$FEED_MIN" ]; then
    avisar "feed" "Feed ao vivo do Cemaden sem leitura nova há $idade min (limite $FEED_MIN). Durante a parada, o alerta fica sem chuva."
else
    normalizar "feed" "feed ao vivo com leitura nova há $idade min"
fi

# Vigia de fora: só pinga quando está tudo bem.
if [ "$problemas" -eq 0 ] && [ -n "$PING_URL" ]; then
    curl -fsS -m 10 --retry 2 "$PING_URL" >/dev/null || log "falha no ping de MAPI_VIGIA_PING_URL"
fi
log "checagem feita: $problemas problema(s)"
exit 0
