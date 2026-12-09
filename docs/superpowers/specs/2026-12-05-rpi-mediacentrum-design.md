# Raspberry Pi 5 (10.0.0.88) jako mediacentrum

## Záměr
Krabička připojená kabelem k televizi, na přehrávání vlastních filmů, seriálů, hudby a fotek. Ostatní obsah Pi se může smazat.

## Mimo rozsah
Netflix a podobné služby, streamování do dalších zařízení (Jellyfin), externí disk.

## Přístupy
- **LibreELEC + Kodi (vybráno):** nejméně údržby, smaže celý disk.
- **Kodi na stávajícím Debianu:** zachová služby, víc ladění. Není potřeba, data se mazat můžou.
- **Jellyfin v Dockeru:** streamovací server, neřeší přehrávání kabelem do TV.

## Postup
1. Volitelně zkopírovat `~/minecraft-archive` (2,6 GB) mimo Pi.
2. Uživatel u Pi: připojit TV (micro HDMI), klávesnici a ethernet, zapnout a spustit síťovou instalaci (podržet Shift). V Imageru zvolit LibreELEC pro Pi 5 a cíl NVMe disk. Tím se disk smaže.
3. Uživatel v úvodním průvodci Kodi: jazyk, síť, zapnout SSH a nastavit si heslo.
4. Nastavit: čeština, HDMI-CEC, rozlišení a zvuk, sdílená složka pro nahrávání médií z PC, knihovny, skin (Arctic Horizon).
5. Starý záznam `austy-minecraft` v Tailscale odebere uživatel.

## Ověření
Pi naběhne z NVMe rovnou do Kodi, ovladač TV funguje, soubor nahraný z PC se objeví v knihovně a přehraje se se zvukem.

## Stav před smazáním (ověřeno 2026-12-05)
- Minecraft běží na `austy-server`, svět i zálohy z 3. a 4. 12. tam jsou.
- Bootloader Pi má `BOOT_ORDER=0xf146` a `NET_INSTALL_AT_POWER_ON=1`.
- `az-shop` a staré zálohy Minecraftu se smažou se souhlasem uživatele.
