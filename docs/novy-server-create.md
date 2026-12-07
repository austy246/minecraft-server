# Nový server s Create (jen vlaky) – podklady

> Stav: **jen průzkum, nic se nedělalo.** Sepsáno 6. 12. 2026. Nový server se bude stavět příště.
> Údaje o verzích jsou z API Modrinthu k 6. 12. 2026 – před stavbou je znovu ověřit.

## Cíl

Nový Minecraft server s módem **Create**, ze kterého půjde používat **jen vlaky**
(koleje, nádraží, signály, vagony…). Současný Paper server (26.1.2) zůstává, jak je.

## Proč ne současný server

- Server běží na **Paperu**, ten umí jen pluginy (Bukkit), ne módy. Create potřebuje **Fabric** nebo **NeoForge**.
- Pluginy `Teams` (koruny, drahokamy) a `SimpleShops` na Fabricu nepoběží – na novém serveru nebudou,
  pokud je nepřepíšeme na módy.

## Doporučená verze: Minecraft 1.20.1 + Fabric

| Mód | Verze (Fabric 1.20.1) | Stav |
| :-- | :-- | :-- |
| Create Fabric (oficiální port) | 6.0.8.1+build.1744 | release, 2. 12. 2025 |
| Create: Steam 'n' Rails (víc vlaků/kolejí, volitelné) | 1.7.4 | release, 6. 12. 2026 |
| Fabric API | dle verze Create | povinná závislost |

Proč 1.20.1:
- Oficiální Create pro Fabric existuje jen pro 1.20.1 (pro novější verze nic oficiálního).
- Pro novější verze (26.1.2, 26.2, 26.3) je jen **Create Fly** – neoficiální port, většinou beta,
  autor sám uvádí nestabilitu. Jediná výhoda: zůstala by verze 26.1.2.

Důsledky:
- Hráči potřebují klienta **1.20.1 + Fabric** a stejné módy jako server.
- Svět z 26.1.2 na 1.20.1 nenačteme – nový server = nový svět (to je v plánu tak jako tak).
- Pi 5 (8 GB) neutáhne Paper a Create server současně – poběží jeden, nebo se přepíná.

## Jak z Create nechat jen vlaky

Create nemá v configu vypínání obsahu po položkách. Možnosti:

1. **KubeJS** (doporučeno, pokud funguje na 1.20.1 Fabric s Create 6.0.8.1 – **ověřit**)
   - Skriptem odebrat všechny recepty módu `create` kromě whitelistu, případně skrýt předměty v JEI.
   - Nejpohodlnější a nejlépe udržovatelné, ale je to další mód (i u hráčů).
2. **Datapack** přepisující recepty
   - Bez dalšího módu. Každý odebraný recept = soubor se stejnou cestou jako v Create (i Create typy:
     mechanické craftění, lis, míchání, sekvenční montáž…). Receptů jsou stovky → vygenerovat skriptem z jaru.
3. **Config Create** – jen dílčí věci (generování rud, rychlosti, limity), obsah nevypne.

Na co myslet:
- Předměty zůstanou v módu → jdou získat přes `/give` a creative, pokud se nezakážou zvlášť.
- Vlaky potřebují základ: ozubená kola, hřídele, andezitová slitina, mechanická ložiska, koleje,
  nádraží, signály, podvozky, ovládání vlaku, rozvrhy. Tohle musí být na whitelistu
  (přesný seznam sestavit po prvním spuštění).

## Postup příště

1. Ověřit aktuální verze Create Fabric, Steam 'n' Rails, Fabric API a KubeJS pro 1.20.1.
2. Rozhodnout KubeJS vs. datapack.
3. Připravit do repa instalační skript pro Pi (Fabric server 1.20.1 + módy) a start skript.
4. Sestavit whitelist vlakových předmětů a skript/datapack, který zbytek odebere.
5. Návod pro hráče (instalace Fabric 1.20.1 + módů), doplnit dokumentaci.
6. Na Pi spouští skripty uživatel (SSH přístup pro Claude zatím není).

## Zdroje

- Create Fabric: https://modrinth.com/project/create-fabric
- Create: Steam 'n' Rails: https://modrinth.com/mod/create-steam-n-rails
- Create Fly: https://modrinth.com/mod/create-fly
