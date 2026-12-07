#!/usr/bin/env bash
# Novy server: Minecraft 1.20.1 Forge, mapa Zeme, tymy svetadilu. Bezi v Dockeru (~/minecraft).
#
#   bash ~/zeme-install/install.sh prepare   # pripravi ~/minecraft/server-zeme, stary server bezi dal
#   bash ~/zeme-install/install.sh switch    # zastavi stary server, archivuje ho a spusti novy
#
# Stary Paper server se presune do ~/minecraft-archive/paper-26.1.2-<datum>, nic se nemaze.
set -euo pipefail

HERE="$(cd "$(dirname "$0")" && pwd)"
BASE="$HOME/minecraft"
NEW="$BASE/server-zeme"
OLD="$BASE/server"
FORGE_VERSION="1.20.1-47.4.28"
IMAGE="eclipse-temurin:21-jre"
UID_GID="$(id -u):$(id -g)"

log() { printf '\n== %s\n' "$*"; }

prepare() {
    log "Stahuji Docker image $IMAGE"
    docker pull -q "$IMAGE"

    mkdir -p "$NEW"
    cd "$NEW"
    if [ ! -d "libraries/net/minecraftforge/forge/$FORGE_VERSION" ]; then
        log "Instaluji Forge $FORGE_VERSION"
        cp "$HERE/forge-$FORGE_VERSION-installer.jar" .
        docker run --rm -u "$UID_GID" -v "$NEW:/server" -w /server "$IMAGE" \
            java -jar "forge-$FORGE_VERSION-installer.jar" --installServer > forge-install.log 2>&1
        rm -f "forge-$FORGE_VERSION-installer.jar" "forge-$FORGE_VERSION-installer.jar.log"
    fi

    log "Kopiruji mody, mapu Zeme a nastaveni"
    mkdir -p mods config/zeme config/voicechat
    rm -f mods/*.jar
    cp "$HERE"/mods/*.jar mods/
    cp "$HERE/earth.bin.gz" config/zeme/
    # AutoModpack: posle hracum mody ze slozky mods (bez zeme a skinrestorer) a ciste klientske mody
    mkdir -p automodpack/host-modpack/main/mods
    [ -f automodpack/automodpack-server.json ] || cp "$HERE/automodpack-server.json" automodpack/
    if [ -d "$HERE/klient-mods" ]; then cp "$HERE"/klient-mods/*.jar automodpack/host-modpack/main/mods/; fi
    echo "eula=true" > eula.txt
    printf -- '-Xms2G\n-Xmx5G\n-XX:+UseG1GC\n-XX:MaxGCPauseMillis=100\n-Djava.net.preferIPv4Stack=true\n' > user_jvm_args.txt

    if [ ! -f server.properties ]; then
        cp "$HERE/server.properties" server.properties
        for key in white-list enforce-whitelist motd server-port max-players; do
            line="$(grep -E "^$key=" "$OLD/server.properties" || true)"
            [ -n "$line" ] && sed -i "s|^$key=.*|$(printf '%s' "$line" | sed 's/[|&\\]/\\&/g')|" server.properties
        done
    fi
    for f in ops.json whitelist.json banned-players.json banned-ips.json usercache.json; do
        [ -f "$OLD/$f" ] && cp "$OLD/$f" .
    done
    if [ -f "$OLD/plugins/voicechat/voicechat-server.properties" ]; then
        cp "$OLD/plugins/voicechat/voicechat-server.properties" config/voicechat/
    fi
    log "Pripraveno v $NEW. Prepnuti: bash $HERE/install.sh switch"
}

switch() {
    [ -f "$NEW/run.sh" ] || { echo "Nejdriv spust: install.sh prepare"; exit 1; }
    cd "$BASE"

    log "Zastavuji stary server"
    docker compose stop minecraft

    if [ -d "$OLD" ]; then
        ARCHIVE="$HOME/minecraft-archive/paper-26.1.2-$(date +%Y-%m-%d_%H-%M)"
        log "Archivuji stary server do $ARCHIVE"
        mkdir -p "$(dirname "$ARCHIVE")"
        mv "$OLD" "$ARCHIVE"
        cp docker-compose.yml "$ARCHIVE/docker-compose.yml.paper"
        cp backup.sh "$ARCHIVE/backup.sh.paper"
    fi
    mv "$NEW" "$OLD"

    log "Upravuji docker-compose.yml a backup.sh"
    sed -i "s|image: eclipse-temurin:25-jre|image: $IMAGE|" docker-compose.yml
    sed -i 's|command: \["java".*\]|command: ["bash", "./run.sh", "nogui"]|' docker-compose.yml
    sed -i 's|mem_limit: 6g|mem_limit: 7g|' docker-compose.yml
    sed -i 's|-C "$BASE/server" world plugins|-C "$BASE/server" world config automodpack|' backup.sh
    grep -E 'image:|command:|mem_limit' docker-compose.yml

    log "Spoustim novy server"
    docker compose up -d minecraft
    echo "Prvni start trva par minut. Konzole: docker attach minecraft (odpojeni Ctrl+P, Ctrl+Q)"
    echo "Server ceka na start: border 20x20 v Praze, nikdo se nehne. Spusteni hry: zeme start"
}

case "${1:-}" in
    prepare) prepare ;;
    switch) switch ;;
    *) echo "Pouziti: $0 prepare|switch"; exit 1 ;;
esac
