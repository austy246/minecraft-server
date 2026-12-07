# Záloha světa

## Automatické zálohy

Záloha běží každý den v 19:00 (cron uživatele `austy`) a drží **2 poslední** zálohy.
Během zálohy server napíše do chatu hlášku, vypne ukládání (`save-off`), uloží svět a po zabalení ho zase zapne.

| Co | Kde |
| :-- | :-- |
| Skript | `~/minecraft/backup.sh` |
| Zálohy | `~/minecraft-backups/world-YYYY-MM-DD_HH-MM.tar.gz` (obsahuje `world`, `config` a `automodpack`) |
| Log | `~/minecraft/backup.log` |

## Reset světa (vytvoření nového)

```bash
cd ~/minecraft
docker compose stop minecraft

# Přesuň starý svět do archivu
mkdir -p ~/minecraft-archive/world-$(date +%Y-%m-%d)
mv server/world ~/minecraft-archive/world-$(date +%Y-%m-%d)/

# Spusť server (vygeneruje nový svět podle mapy Země, level-type=zeme\:earth)
docker compose up -d minecraft
```

Nový svět začne v čekání na start (spawn v Praze, border 20 × 20). Hru spustíš příkazem `zeme start`.
Týmy a hlasy jsou uložené ve světě (`world/data/zeme.dat`), takže reset světa resetuje i týmy.

## Obnovení ze zálohy

```bash
cd ~/minecraft
docker compose stop minecraft

cd server
mv world ~/minecraft-archive/world-pred-obnovou-$(date +%Y-%m-%d_%H-%M)
tar -xzf ~/minecraft-backups/world-YYYY-MM-DD_HH-MM.tar.gz world

cd ~/minecraft
docker compose up -d minecraft
```

Bez `world` na konci se rozbalí i `config` a přepíše současné nastavení módů.

## Starý Paper svět

Svět ze starého Paper serveru (verze 26.1.2) je v `~/minecraft-archive/paper-26.1.2-2026-12-07_21-05/`
i s pluginy, `docker-compose.yml.paper` a `backup.sh.paper`. Na Forge 1.20.1 se otevřít nedá (je z novější verze).
