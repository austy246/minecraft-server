# Připojení k serveru

## Adresa

| Adresa | kitchen-bases.gl.joinmc.link |
| :---- | :---- |
| **Port** | 25565 (výchozí) |
| **Verze** | Java Edition **1.20.1** s **Forge** |

Lokálně (ve stejné síti): `10.0.0.138:25565`. Bedrock Edition se připojit nemůže.

## Instalace pro hráče

Forge ani módy nikdo ručně instalovat nemusí. Balíček obsahuje jen Forge a mód **AutoModpack**,
ostatní módy si hra stáhne ze serveru sama.

### 1. Nainstaluj balíček (jednou)

**A) Máš originální Minecraft:** nainstaluj **Modrinth App** (https://modrinth.com/app) nebo **Prism Launcher**
(https://prismlauncher.org) a přetáhni do něj soubor **`zeme-1.0.0.mrpack`**
(Modrinth App: *Library → +*, Prism: *Add Instance → Import*). Spusť instanci **Zeme**, server už je v seznamu.

**B) TLauncher, SKlauncher nebo oficiální launcher:** zavři launcher a obsah **`zeme-minecraft-1.0.0.zip`**
rozbal do složky `.minecraft` (Windows: `Win+R` → `%appdata%\.minecraft`). V launcheru vyber verzi
**1.20.1-forge-47.4.28** (oficiální launcher: *Instalace → Nová instalace → Verze: release 1.20.1-forge-47.4.28*)
a přidej hře aspoň 4 GB RAM. Server přidej ručně (adresa nahoře).

### 2. První připojení

1. Připoj se na server. Hra ukáže **otisk certifikátu** serveru. Zkopíruj do ní tenhle kód (je veřejný, stejný pro všechny):

   ```
   81e94af3faca1584a39e782d30797206bf8d0698adc4ef1afecf6992793e3261
   ```

   Chrání tě to, aby ti nikdo cizí nepodstrčil vlastní módy. Ptá se jen jednou.
2. Potvrď stažení módů (asi 57 MB).
3. Restartuj hru a připoj se znovu. Hotovo.

Když se na serveru změní módy, hra při připojení sama stáhne novou verzi a požádá o restart.
Stažené módy jsou v `.minecraft/automodpack/modpacks/Zeme/mods/`, složka `mods` zůstane prázdná (kromě AutoModpacku).

### Módy, které hra stáhne

| Mód | Verze |
| :-- | :-- |
| Create | 6.0.8 |
| Alex's Mobs | 1.22.9 |
| Citadel | 2.6.3 |
| Open Parties and Claims | 0.34.1 |
| Xaero's World Map | 1.47.0 |
| Simple Voice Chat | 2.6.27 |
| FallingTree | 4.3.6 |

Balíčky vyrábí [server/build_client_packs.py](../server/build_client_packs.py). Nový balíček je potřeba jen při změně
verze Forge nebo AutoModpacku, změny ostatních módů si hráči stáhnou sami.

## Ovládání

| Klávesa | Co dělá |
| :-- | :-- |
| M | mapa světa, zabraná území jsou vybarvená podle světadílu |
| V | voice chat menu |

## Účty a skiny (online-mode=false)

Server běží v režimu `online-mode=false`, takže se připojí originální i non-premium (cracked) hráči.
Skiny se v offline režimu nenačtou samy, řeší to mód **SkinRestorer**:

| Příkaz | Co dělá |
| :---- | :---- |
| `/skin set mojang <jméno>` | skin libovolného Mojang účtu |
| `/skin set ...` | další zdroje skinu (odkaz na PNG apod.), napiš `/skin set ` a Tab ukáže možnosti |
| `/skin clear` | vrátí výchozí skin |
| `/skin refresh` | znovu načte skin |
