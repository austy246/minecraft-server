# Připojení k serveru

## Adresa

| Adresa | kitchen-bases.gl.joinmc.link |
| :---- | :---- |
| **Port** | 25565 (výchozí) |
| **Verze** | Java Edition **1.20.1** s **Forge** |

Lokálně (ve stejné síti): `10.0.0.138:25565`. Bedrock Edition se připojit nemůže.

## Instalace pro hráče (jednou)

1. Nainstaluj **Forge 1.20.1** (verze 47.4.28): stáhni installer z https://files.minecraftforge.net
   (Minecraft 1.20.1 → *Installer*), spusť ho a zvol **Install client**.
2. Do složky `mods` vlož všechny módy z balíčku (`mods-klient.zip`) nebo je stáhni podle tabulky níže:
   - Windows: `%appdata%\.minecraft\mods\`
   - Mac: `~/Library/Application Support/minecraft/mods/`
3. V launcheru vyber profil **forge** a spusť hru. Doporučeno přidělit aspoň 4 GB RAM
   (Instalace → forge → Další možnosti → `-Xmx4G`).

| Mód | Soubor |
| :-- | :-- |
| Create | `create-1.20.1-6.0.8.jar` |
| Alex's Mobs | `alexsmobs-1.22.9.jar` |
| Citadel | `citadel-2.6.3-1.20.1.jar` |
| Open Parties and Claims | `open-parties-and-claims-forge-1.20.1-0.34.1.jar` |
| Xaero's World Map | `xaeroworldmap-forge-1.20.1-1.47.0.jar` |
| Simple Voice Chat | `voicechat-forge-1.20.1-2.6.27.jar` |
| FallingTree | `FallingTree-1.20.1-4.3.6.jar` |

Odkazy na stažení jsou v [server/mods.txt](../server/mods.txt).
Starý Fabric mod Simple Voice Chat pro novou verzi nefunguje, použij verzi pro Forge 1.20.1.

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
