# Správa serveru

Server běží na počítači **austy-server** (x86, Ryzen 3 2200GE, 14 GB RAM, Debian 13), v síti `10.0.0.138`, vzdáleně přes Tailscale.
Minecraft i Playit běží v **Dockeru** (`~/minecraft/docker-compose.yml`).

## Struktura souborů

```
/home/austy/
├── minecraft/
│   ├── docker-compose.yml           # služby minecraft (eclipse-temurin:21-jre) a playit
│   ├── .env                         # SECRET_KEY pro Playit (neposílat nikam)
│   ├── backup.sh                    # denní záloha (world + config + automodpack), drží 2 poslední
│   └── server/                      # Forge server (připojený do kontejneru jako /server)
│       ├── run.sh                   # spouštěč Forge (volá ho docker-compose)
│       ├── user_jvm_args.txt        # RAM: -Xms2G -Xmx5G (kontejner má limit 7 GB)
│       ├── server.properties        # level-type=zeme\:earth
│       ├── libraries/               # Forge a Minecraft
│       ├── mods/                    # módy (viz docs/mody.md)
│       ├── automodpack/             # posílání módů hráčům: konfigurace, certifikát, host-modpack/main/mods = módy jen pro hráče
│       ├── config/
│       │   ├── zeme/earth.bin.gz    # data mapy Země
│       │   └── voicechat/voicechat-server.properties
│       └── world/                   # svět (Nether a End uvnitř), world/data/zeme.dat = týmy, start hry
├── minecraft-backups/
├── minecraft-archive/
│   └── paper-26.1.2-2026-12-07_21-05/   # starý Paper server se starým světem
└── zeme-install/                    # instalační balíček nového serveru
```

## Důležité příkazy

| Akce | Příkaz (v `~/minecraft`) |
| :---- | :---- |
| Stav | `docker ps` |
| Spustit / vypnout server | `docker compose up -d minecraft` / `docker compose stop minecraft` |
| Restartovat server | `docker compose restart minecraft` |
| Log | `docker logs -f --tail 100 minecraft` |
| Konzole | `docker attach minecraft` (odpojení **Ctrl+P, Ctrl+Q**, ne Ctrl+C) |
| Ruční záloha | `~/minecraft/backup.sh` |

### Minecraft konzole

| Příkaz | Co dělá |
| :---- | :---- |
| `stop` | Bezpečně vypne server (Docker ho znovu nespustí jen po `docker compose stop`) |
| `op <jméno>` | Dá hráči admin práva |
| `whitelist on` / `whitelist add <jméno>` | Whitelist |
| `forge tps` | Výkon serveru |
| `zeme start` | Spustí hru (otevře border na celou mapu) |
| `zeme lobby` | Vrátí čekání na start |

## Instalace (nový svět)

Balíček `~/zeme-install/` obsahuje `install.sh`, `server.properties`, Forge installer, serverové módy
(včetně `zeme-1.0.0.jar`) a data mapy `earth.bin.gz`. Skript je v repozitáři [server/install.sh](../server/install.sh).

```bash
bash ~/zeme-install/install.sh prepare   # připraví ~/minecraft/server-zeme, starý server běží dál
bash ~/zeme-install/install.sh switch    # zastaví starý server, archivuje ho a spustí nový
```

`switch` přesune starý server do `~/minecraft-archive/`, upraví `docker-compose.yml`
(Java 21, `bash ./run.sh nogui`, limit 7 GB) a `backup.sh` (zálohuje `world`, `config` a `automodpack`).

### Aktualizace módu Zeme

```bash
# na PC
cd zememod && ./gradlew build
scp build/libs/zeme-1.0.0.jar austy@10.0.0.138:~/minecraft/server/mods/
# na serveru
cd ~/minecraft && docker compose restart minecraft
```

## Autostart a cron

Kontejnery mají `restart: unless-stopped`, po startu počítače se spustí samy.

```
0 19 * * * /home/austy/minecraft/backup.sh >> /home/austy/minecraft/backup.log 2>&1
```
