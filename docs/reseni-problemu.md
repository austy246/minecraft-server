# Řešení problémů

Všechny příkazy se spouští na serveru (`ssh austy@10.0.0.138`) ve složce `~/minecraft`.

## Server neběží

1. Stav: `docker ps -a` (kontejner `minecraft` má být `Up`).
2. Proč spadl: `docker logs --tail 200 minecraft`, podrobně `server/logs/latest.log`, pády v `server/crash-reports/`.
3. Spusť: `docker compose up -d minecraft`.

## Playit nefunguje

1. Stav a log: `docker ps`, `docker logs --tail 50 playit`.
2. Restart: `docker compose restart playit`.

## Server je pomalý

- V konzoli `forge tps` (má být 20). Viz [Výkon](vykon.md).
- Paměť: `docker stats minecraft` (limit kontejneru 7 GB, Java max 5 GB v `server/user_jvm_args.txt`).

## Skin se nezobrazuje

1. Hráč musí skin nastavit přes `/skin set mojang <jméno>` (offline režim nenačítá skiny automaticky).
2. Ověř, že SkinRestorer běží: v `server/logs/latest.log` hledej `skinrestorer`.

## Hráč se nemůže pohnout

- Hra ještě nezačala (`zeme start` v konzoli), nebo hráč nemá tým (`/join team <světadíl>`).

## Hráče to při připojení vyhodí (mod mismatch)

- Hráč musí mít Forge 1.20.1 a stejné verze módů jako server (viz [Připojení](pripojeni.md)).

## Server se nespustí: „Chybi mapa Zeme“

- Chybí `~/minecraft/server/config/zeme/earth.bin.gz`. Nahraj ho znovu (viz [Módy](mody.md#mapa-země)).
