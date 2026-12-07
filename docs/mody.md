# Módy

Server běží na **Minecraft 1.20.1 + Forge 47.4.28**. Seznam módů s odkazy a SHA-1 je v [server/mods.txt](../server/mods.txt).

| Mód | Verze | Kde | K čemu |
| :-- | :-- | :-- | :-- |
| Zeme (vlastní) | 1.0.0 | server | mapa Země, týmy světadílů, král, čekání na start |
| Create | 6.0.8 | server + hráči | stroje, mechanika, zinek |
| Alex's Mobs | 1.22.9 | server + hráči | nová zvířata a příšery |
| Citadel | 2.6.3 | server + hráči | knihovna pro Alex's Mobs |
| Open Parties and Claims | 0.34.1 | server + hráči | zabírání území, party |
| Xaero's World Map | 1.47.0 | hráči | mapa světa na klávese **M** |
| Simple Voice Chat | 2.6.27 | server + hráči | hlasový chat podle vzdálenosti |
| FallingTree | 4.3.6 | server + hráči | skácení celého stromu (náhrada TreeTimber) |
| SkinRestorer | 2.11.1 | server | skiny v offline režimu (náhrada SkinsRestorer) |
| AutoModpack | 4.0.7 | server + hráči | při připojení pošle hráčům módy ze serveru |

Pluginy ze starého Paper serveru (SimpleShops, MaceLimiter, FPAntiFreeCam, Teams) na Forge nefungují.
Palice (Mace) v 1.20.1 ještě neexistuje, takže MaceLimiter není potřeba.

## Zeme (vlastní mód)

Zdrojový kód: [zememod/](../zememod/). Mód je jen na serveru, hráči ho instalovat nemusí.

### Mapa Země

- Svět je ve válcovém zobrazení: **10 240 bloků** dokola Země (1 blok ≈ 3,9 km), od 85° s. š. (Grónsko) po 60° j. š. (Ohňová země). Antarktida chybí.
- `x = zeměpisná délka × 28,44`, `z = −zeměpisná šířka × 28,44`. Praha je zhruba na `410, −1425`.
- Výšky jsou z dat **ETOPO 2022** (NOAA), biomy podle klimatu **Köppen-Geiger** (Kottek a kol. 2006) a nadmořské výšky.
- Tvar terénu jde z mapy, jeskyně, rudy, vesnice a moby jsou vanilla (a z Create / Alex's Mobs). Svět se generuje průběžně, jak hráči chodí.
- Data mapy: `config/zeme/earth.bin.gz` na serveru. Vyrábí je `zememod/tools/build_earth.py`
  (vstupy: `ETOPO_2022_v1_60s_N90W180_surface.nc` z ngdc.noaa.gov a `Koeppen-Geiger-ASCII.txt` z koeppen-geiger.vu-wien.ac.at).
- Typ světa se zapíná v `server.properties`: `level-type=zeme\:earth` (platí jen pro nově vytvořený svět).

![Evropa](obrazky/mapa-evropa.png)

### Čekání na start

Nový svět začíná v režimu čekání:

- spawn je v Praze, border **20 × 20** bloků,
- nikdo se nemůže hýbat, kopat ani bojovat (výjimka: hráči v creativu / spectatoru),
- hráči si mezitím můžou vybrat tým (`/join team`).

| Příkaz (op) | Co dělá |
| :-- | :-- |
| `/zeme start` | spustí hru: border na celou mapu (10 240), hráči s týmem se můžou hýbat |
| `/zeme lobby` | vrátí čekání na start (border 20 × 20, všechny teleportuje na spawn) |
| `/zeme mapa <x> <z> <velikost> <měřítko>` | vykreslí pohled shora do `world/zeme-mapy/*.png` (jen malé oblasti, blokuje server) |

### Týmy (světadíly)

**Evropa, Afrika, Severní Asie, Jižní Asie, Severní Amerika, Jižní Amerika, Austrálie.**

- `/join team` ukáže světadíly a kdo v nich je (klik = vstup), `/join team <světadíl>` tě přidá. Do konce měsíce se nedá změnit.
- Hráč bez týmu se nemůže hýbat ani hrát.
- 1. dne každého měsíce (Europe/Prague) se týmy, hlasy a králové resetují.
- Zranit se můžou i hráči ze stejného světadílu. Zabití nikoho nepřevádí do jiného týmu.
- Jméno v tabu a nad hlavou má prefix `[Světadíl]` v barvě týmu.
- Zabrané území (Open Parties and Claims) dostane barvu a jméno světadílu, takže je na mapě (M) vidět, který světadíl má jakou zemi.

**Král:** `/king` (od 4. dne v měsíci) otevře menu s hlavami členů světadílu, klik = hlas (lze změnit). Král je ten s nejvíc hlasy a má prefix `[👑 Světadíl]`.

### Build

```bash
cd zememod
./gradlew build          # vznikne build/libs/zeme-1.0.0.jar (potřebuje JDK 17+, Gradle si stáhne JDK 17)
./gradlew runServer      # testovací server ve zememod/run (potřebuje run/config/zeme/earth.bin.gz)
```

## Open Parties and Claims (zabírání území)

- Mapa: klávesa **M** (Xaero's World Map), zabrané chunky jsou vybarvené.
- Zabírání: v mapě pravým klikem na chunk, nebo `/openpac-claims claim`.
- Party: `/openpac-parties create`, `/openpac-parties invite <hráč>`.
- Konfigurace: `config/openpartiesandclaims-server.toml`.

## AutoModpack (posílání módů hráčům)

- Hráči mají jen Forge a AutoModpack. Při připojení si stáhnou módy ze serveru a po restartu hrají (viz [Připojení](pripojeni.md)).
- Stahuje se přes port Minecraftu (25565), Playit nic dalšího nepotřebuje.
- Konfigurace: `server/automodpack/automodpack-server.json` (šablona v [server/automodpack-server.json](../server/automodpack-server.json)).
  Posílá všechny `mods/*.jar` kromě `zeme-*` a `skinrestorer-*` (ty jsou jen pro server).
- Módy jen pro hráče (Xaero's World Map) jsou v `server/automodpack/host-modpack/main/mods/`.
- Přidání nebo aktualizace módu: nahraj jar do `mods/` (nebo do `host-modpack/main/mods/`, když je jen pro hráče)
  a restartuj server. Hráči dostanou novou verzi při dalším připojení.
- Otisk certifikátu (hráči ho zadávají při prvním připojení): `/automodpack host fingerprint` v konzoli.
  Certifikát je v `server/automodpack/.private/` a je v denní záloze. Když se ztratí, vznikne nový a hráči musí ověřit nový otisk.

## Simple Voice Chat

- Konfigurace: `config/voicechat/voicechat-server.properties` (převzato ze starého serveru: `voice_host=bay-inquiry.gl.at.ply.gg:46128`, `port=24454`).
- Hráči potřebují mod Simple Voice Chat pro **Forge 1.20.1** (je v balíčku módů).

| Klávesa | Funkce |
| :---- | :---- |
| V | Otevře voice chat menu |
| Caps Lock | Push-to-talk (výchozí) |

## FallingTree

Sekerou skácíš celý strom. Nastavení: `config/fallingtree-server.toml`.
