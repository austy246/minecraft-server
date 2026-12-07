# Výkon

## Doporučený počet hráčů

- Limit v `server.properties`: `max-players=20`, `view-distance=10`, `simulation-distance=8` (Forge + Create je náročnější než Paper)
- **3-5 hráčů** — plynulý zážitek
- **6-8 hráčů** — hratelné
- **10+ hráčů** — možné lagy

## Hardware

- austy-server: Ryzen 3 2200GE, 14 GB RAM. Minecraft má v Dockeru limit 7 GB, Java 2–5 GB.
- Po přepnutí (prázdný server, čekání na start): 20 TPS, průměrný tick ~10 ms.
- Nový terén se generuje, jak hráči chodí. Rychlé létání (elytra) do neprozkoumaných míst server zatíží nejvíc.
