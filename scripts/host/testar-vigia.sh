#!/usr/bin/env bash
# Testes do vigia.sh sem Docker: dublês de docker, df, logger e curl numa pasta temporária.
# Uso: bash scripts/host/testar-vigia.sh   (sai com 1 se algum caso falhar)
set -uo pipefail
AQUI=$(cd "$(dirname "$0")" && pwd)
T=$(mktemp -d)
trap 'rm -rf "$T"' EXIT
mkdir -p "$T/bin"

# docker dublê: estado vem de $T/estado-<contêiner> ("running healthy", "exited none"...); idade do feed de $T/feed.
cat > "$T/bin/docker" <<'EOF'
#!/usr/bin/env bash
echo "docker $*" >> "$VIGIA_T/chamadas"
case "$1" in
  info) echo /var/lib/docker ;;
  inspect) f="$VIGIA_T/estado-${@: -1}"; [ -f "$f" ] && cat "$f" || exit 1 ;;
  exec) [ -f "$VIGIA_T/feed" ] && cat "$VIGIA_T/feed" || exit 1 ;;
  start|restart) exit 0 ;;
esac
EOF
cat > "$T/bin/df" <<'EOF'
#!/usr/bin/env bash
case "$1" in --output=source) echo "Filesystem"; echo "/dev/dublê" ;; *) echo "Use%"; echo " $(cat "$VIGIA_T/disco")%" ;; esac
EOF
cat > "$T/bin/logger" <<'EOF'
#!/usr/bin/env bash
exit 0
EOF
cat > "$T/bin/notify-send" <<'EOF'
#!/usr/bin/env bash
echo "notify-send ${@: -1}" >> "$VIGIA_T/chamadas"
EOF
cat > "$T/bin/curl" <<'EOF'
#!/usr/bin/env bash
echo "curl ${@: -1}" >> "$VIGIA_T/chamadas"
EOF
chmod +x "$T/bin/"*

falhas=0
preparar() {  # preparar <disco%> <feed min> <estado db> <estado api> <estado ai>
    rm -rf "$T/est" "$T/chamadas"; touch "$T/chamadas"
    echo "$1" > "$T/disco"; echo "$2" > "$T/feed"
    echo "$3" > "$T/estado-mapi-db"; echo "$4" > "$T/estado-mapi-api"; echo "$5" > "$T/estado-mapi-ai"
}
rodar() {
    VIGIA_T="$T" PATH="$T/bin:$PATH" MAPI_VIGIA_ESTADO="$T/est" MAPI_VIGIA_DOCKER=docker MAPI_VIGIA_DISCOS="/" \
        MAPI_VIGIA_AVISO_URL="https://aviso.exemplo" MAPI_VIGIA_PING_URL="https://ping.exemplo" env "$@" \
        bash "$AQUI/vigia.sh" > "$T/saida" 2>&1
}
tem() { grep -q -- "$2" "$T/$1"; }
caso() {  # caso <nome> <condição>
    if eval "$2"; then echo "ok    $1"; else echo "FALHA $1"; falhas=$((falhas + 1)); sed 's/^/      /' "$T/saida"; fi
}

preparar 50 10 "running healthy" "running healthy" "running healthy"; rodar
caso "tudo bem: pinga o vigia de fora e não avisa" 'tem chamadas "curl https://ping.exemplo" && ! tem chamadas "aviso.exemplo"'

preparar 95 10 "running healthy" "running healthy" "running healthy"; rodar
caso "disco a 95%: avisa e não pinga" 'tem chamadas "curl https://aviso.exemplo" && ! tem chamadas "ping.exemplo" && tem saida "AVISO disco_"'

rodar
caso "disco a 95% de novo: não repete o aviso antes de 6 h" '[ "$(grep -c "AVISO disco_" "$T/saida")" = 0 ]'

echo 50 > "$T/disco"; rodar
caso "disco volta a 50%: avisa normalizado" 'tem saida "NORMALIZADO disco_"'

preparar 50 10 "running healthy" "running unhealthy" "running healthy"; rodar
caso "api doente na 1ª checagem: ainda não reinicia" '! tem chamadas "docker restart mapi-api"'
rodar
caso "api doente na 2ª checagem: reinicia e avisa" 'tem chamadas "docker restart mapi-api" && tem saida "AVISO conteiner-mapi-api"'

preparar 50 10 "running healthy" "exited none" "running healthy"; rodar
caso "api parada: docker start" 'tem chamadas "docker start mapi-api"'

preparar 50 10 "running healthy" "exited none" "running healthy"; rodar MAPI_VIGIA_DRY=1
caso "ensaio (DRY=1): não religa" '! tem chamadas "docker start" && tem saida "ensaio: faria"'

preparar 50 10 "running healthy" "exited none" "running healthy"; mkdir -p "$T/est"; touch "$T/est/pausa"; rodar
caso "pausa ligada: não religa" '! tem chamadas "docker start" && tem saida "pausa ligada"'

preparar 50 75 "running healthy" "running healthy" "running healthy"; rodar
caso "feed sem leitura nova há 75 min: avisa" 'tem saida "AVISO feed" && ! tem chamadas "ping.exemplo"'

preparar 50 60 "running healthy" "running healthy" "running healthy"; rodar
caso "feed com 60 min: no limite, não avisa" '! tem saida "AVISO feed"'

preparar 50 10 "exited none" "running healthy" "running healthy"; rm -f "$T/feed"; rodar
caso "banco parado: religa e avisa que o feed não pôde ser medido" 'tem chamadas "docker start mapi-db" && tem saida "AVISO feed: Não deu"'

preparar 50 10 "running healthy" "running healthy" "restarting none"; rodar
caso "ia em laço de reinício: avisa sem religar" 'tem saida "AVISO conteiner-mapi-ai" && ! tem chamadas "docker start mapi-ai"'

preparar 95 10 "running healthy" "running healthy" "running healthy"; rodar MAPI_VIGIA_DESKTOP=1
caso "aviso na área de trabalho com MAPI_VIGIA_DESKTOP=1" 'tem chamadas "notify-send Disco"'

preparar 95 10 "running healthy" "running healthy" "running healthy"; rodar
caso "sem MAPI_VIGIA_DESKTOP: não chama notify-send" '! tem chamadas "notify-send"'

echo; [ "$falhas" -eq 0 ] && echo "todos os casos passaram" || echo "$falhas caso(s) falharam"
[ "$falhas" -eq 0 ]
