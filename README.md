# Minecraft Server

> Aktualizováno: prosinec 2026 (v4, nahrazuje v3).
> Hlavní změny oproti v3: **nový svět podle mapy Země**, server přešel z Paper 26.1.2 na **Forge 1.20.1**
> (módy Create a Alex's Mobs), týmy jsou **světadíly**, pluginy nahradily módy.

## Základní informace

| Položka | Hodnota |
| :---- | :---- |
| Zařízení | austy-server (x86, Ryzen 3 2200GE, 14 GB RAM), `10.0.0.138`, Tailscale |
| OS | Debian 13 (trixie), server běží v Dockeru (`~/minecraft`) |
| Minecraft verze | 1.20.1 (Forge 47.4.28, Java 21) |
| Módy | Zeme (vlastní), Create, Alex's Mobs, Open Parties and Claims, Xaero's World Map, Simple Voice Chat, FallingTree, SkinRestorer, AutoModpack |
| Svět | mapa Země 10 240 bloků, spawn v Praze |
| Vzdálený přístup | Playit.gg |

## Dokumentace

| Dokument | Obsah |
| :---- | :---- |
| [Připojení a účty](docs/pripojeni.md) | Instalace pro hráče (balíček + AutoModpack), adresy, skiny |
| [Módy](docs/mody.md) | Mapa Země, týmy světadílů, král, start hry, módy |
| [Správa serveru](docs/sprava.md) | Instalace, struktura souborů, příkazy, autostart |
| [Zálohy](docs/zalohy.md) | Automatické zálohy, reset světa, obnovení |
| [Playit.gg tunely](docs/playit.md) | Tunely pro Java a Voice Chat |
| [Výkon](docs/vykon.md) | Doporučený počet hráčů |
| [Řešení problémů](docs/reseni-problemu.md) | Server/Playit/skiny nefungují |

## Repozitář

| Složka | Obsah |
| :---- | :---- |
| `zememod/` | Forge mód Zeme (mapa Země, týmy) a nástroj na výrobu dat mapy |
| `server/` | instalační skript serveru, `server.properties`, seznam módů |
| `teamplugin/`, `maceplugin/`, `resourcepack/` | archiv: pluginy starého Paper serveru (už se nepoužívají) |

## Užitečné odkazy

- **Minecraft Forge:** https://files.minecraftforge.net
- **Create:** https://modrinth.com/mod/create
- **Alex's Mobs:** https://modrinth.com/mod/alexs-mobs
- **Playit.gg:** https://playit.gg
