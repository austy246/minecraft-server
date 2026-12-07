# Připojení k serveru

## Adresa

| Adresa | kitchen-bases.gl.joinmc.link |
| :---- | :---- |
| **Port** | 25565 (výchozí) |
| **Verze** | Java Edition **1.20.1** s **Forge** |

Lokálně (ve stejné síti): `10.0.0.138:25565`. Bedrock Edition se připojit nemůže.

## Instalace pro hráče

Forge nikdo ručně instalovat nemusí. Vyber si jednu z cest:

### A) Modpack (máš originální Minecraft)

1. Nainstaluj **Modrinth App** (https://modrinth.com/app) nebo **Prism Launcher** (https://prismlauncher.org) a přihlas se Microsoft účtem.
2. Soubor **`zeme-1.0.0.mrpack`** přetáhni do launcheru (Modrinth App: *Library → +*, Prism: *Add Instance → Import*).
3. Launcher sám stáhne Minecraft 1.20.1, Forge a všechny módy. Spusť instanci **Zeme**, server už je v seznamu serverů.

### B) Hotová složka (TLauncher, SKlauncher nebo oficiální launcher)

1. Zavři launcher.
2. Obsah **`zeme-minecraft-1.0.0.zip`** rozbal do složky `.minecraft` (Windows: `Win+R` → `%appdata%\.minecraft`).
   Když se zeptá na přepsání, dej *Ano*. Jestli už máš ve složce `mods` jiné módy, přesuň je předtím jinam.
3. V launcheru vyber verzi **1.20.1-forge-47.4.28**:
   - TLauncher / SKlauncher: je rovnou v seznamu verzí.
   - Oficiální launcher: *Instalace → Nová instalace → Verze: release 1.20.1-forge-47.4.28*.
4. Přidej hře aspoň 4 GB RAM (v nastavení launcheru, nebo argument `-Xmx4G`) a připoj se na adresu výše.

### Módy v balíčcích

| Mód | Soubor |
| :-- | :-- |
| Create | `create-1.20.1-6.0.8.jar` |
| Alex's Mobs | `alexsmobs-1.22.9.jar` |
| Citadel | `citadel-2.6.3-1.20.1.jar` |
| Open Parties and Claims | `open-parties-and-claims-forge-1.20.1-0.34.1.jar` |
| Xaero's World Map | `xaeroworldmap-forge-1.20.1-1.47.0.jar` |
| Simple Voice Chat | `voicechat-forge-1.20.1-2.6.27.jar` |
| FallingTree | `FallingTree-1.20.1-4.3.6.jar` |

Balíčky vyrábí [server/build_client_packs.py](../server/build_client_packs.py) podle [server/mods.txt](../server/mods.txt).
Po změně módů na serveru je potřeba vyrobit nové balíčky (vyšší `--verze`) a poslat je hráčům.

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
