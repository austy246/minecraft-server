package cz.minecraft.zeme.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;

import java.util.EnumMap;
import java.util.Map;
import java.util.stream.Stream;

/** Biomy podle klimatu (Koppen-Geiger), nadmorske vysky a zemepisne sirky skutecne Zeme. */
public final class EarthBiomeSource extends BiomeSource {

    public static final Codec<EarthBiomeSource> CODEC = RecordCodecBuilder.create(i -> i.group(
            RegistryOps.retrieveGetter(Registries.BIOME)
    ).apply(i, i.stable(EarthBiomeSource::new)));

    private enum B {
        OCEAN(Biomes.OCEAN), DEEP_OCEAN(Biomes.DEEP_OCEAN), WARM_OCEAN(Biomes.WARM_OCEAN),
        LUKEWARM_OCEAN(Biomes.LUKEWARM_OCEAN), DEEP_LUKEWARM_OCEAN(Biomes.DEEP_LUKEWARM_OCEAN),
        COLD_OCEAN(Biomes.COLD_OCEAN), DEEP_COLD_OCEAN(Biomes.DEEP_COLD_OCEAN),
        FROZEN_OCEAN(Biomes.FROZEN_OCEAN), DEEP_FROZEN_OCEAN(Biomes.DEEP_FROZEN_OCEAN),
        BEACH(Biomes.BEACH), SNOWY_BEACH(Biomes.SNOWY_BEACH), MANGROVE_SWAMP(Biomes.MANGROVE_SWAMP),
        SWAMP(Biomes.SWAMP),
        JUNGLE(Biomes.JUNGLE), BAMBOO_JUNGLE(Biomes.BAMBOO_JUNGLE), SPARSE_JUNGLE(Biomes.SPARSE_JUNGLE),
        SAVANNA(Biomes.SAVANNA), SAVANNA_PLATEAU(Biomes.SAVANNA_PLATEAU),
        WINDSWEPT_SAVANNA(Biomes.WINDSWEPT_SAVANNA),
        DESERT(Biomes.DESERT), BADLANDS(Biomes.BADLANDS), ERODED_BADLANDS(Biomes.ERODED_BADLANDS),
        WOODED_BADLANDS(Biomes.WOODED_BADLANDS),
        PLAINS(Biomes.PLAINS), SUNFLOWER_PLAINS(Biomes.SUNFLOWER_PLAINS), FOREST(Biomes.FOREST),
        FLOWER_FOREST(Biomes.FLOWER_FOREST), BIRCH_FOREST(Biomes.BIRCH_FOREST),
        DARK_FOREST(Biomes.DARK_FOREST), CHERRY_GROVE(Biomes.CHERRY_GROVE), MEADOW(Biomes.MEADOW),
        TAIGA(Biomes.TAIGA), OLD_GROWTH_SPRUCE_TAIGA(Biomes.OLD_GROWTH_SPRUCE_TAIGA),
        SNOWY_TAIGA(Biomes.SNOWY_TAIGA), SNOWY_PLAINS(Biomes.SNOWY_PLAINS), ICE_SPIKES(Biomes.ICE_SPIKES),
        GROVE(Biomes.GROVE), SNOWY_SLOPES(Biomes.SNOWY_SLOPES), FROZEN_PEAKS(Biomes.FROZEN_PEAKS),
        JAGGED_PEAKS(Biomes.JAGGED_PEAKS), STONY_PEAKS(Biomes.STONY_PEAKS),
        WINDSWEPT_HILLS(Biomes.WINDSWEPT_HILLS), WINDSWEPT_FOREST(Biomes.WINDSWEPT_FOREST);

        final ResourceKey<Biome> key;

        B(ResourceKey<Biome> key) {
            this.key = key;
        }
    }

    private final HolderGetter<Biome> biomes;
    private final Map<B, Holder<Biome>> holders = new EnumMap<>(B.class);

    public EarthBiomeSource(HolderGetter<Biome> biomes) {
        this.biomes = biomes;
        for (B b : B.values()) {
            holders.put(b, biomes.getOrThrow(b.key));
        }
    }

    @Override
    protected Codec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return holders.values().stream().distinct();
    }

    @Override
    public Holder<Biome> getNoiseBiome(int qx, int qy, int qz, Climate.Sampler sampler) {
        return holders.get(pick((qx << 2) + 2, (qz << 2) + 2));
    }

    private static B pick(int x, int z) {
        EarthData d = EarthData.get();
        float e = d.elevation(x, z);
        double lon = d.longitude(x);
        double lat = d.latitude(z);
        double alat = Math.abs(lat);
        double n = Noise.value(x / 56.0, z / 56.0, 11);

        if (e < 0) {
            boolean deep = e < -1800;
            if (alat > 62) {
                return deep ? B.DEEP_FROZEN_OCEAN : B.FROZEN_OCEAN;
            }
            if (alat > 45) {
                return deep ? B.DEEP_COLD_OCEAN : B.COLD_OCEAN;
            }
            if (alat > 28) {
                return deep ? B.DEEP_OCEAN : B.OCEAN;
            }
            if (deep) {
                return B.DEEP_LUKEWARM_OCEAN;
            }
            return alat > 18 ? B.LUKEWARM_OCEAN : B.WARM_OCEAN;
        }

        // hranice klimatu trochu rozvlnit, at nejsou hranate
        double jl = (Noise.value(x / 24.0, z / 24.0, 21) - 0.5) * 0.7;
        double jb = (Noise.value(x / 24.0, z / 24.0, 37) - 0.5) * 0.7;
        String k = d.koppen(lon + jl, lat + jb);
        char g = k.isEmpty() ? 'C' : k.charAt(0);
        boolean cold = g == 'E' || k.startsWith("Dfc") || k.startsWith("Dfd") || k.startsWith("Dwc")
                || k.startsWith("Dwd") || k.startsWith("Dsc");

        if (k.equals("EF")) {
            return n < 0.15 ? B.ICE_SPIKES : B.SNOWY_PLAINS;
        }

        if (e < 25 && nearSea(d, x, z)) {
            if (g == 'A' && n < 0.3) {
                return B.MANGROVE_SWAMP;
            }
            return cold || alat > 60 ? B.SNOWY_BEACH : B.BEACH;
        }

        // hory
        if (e > 4800 && g != 'B') {
            return n < 0.6 ? B.JAGGED_PEAKS : B.FROZEN_PEAKS;
        }
        if (e > 3200) {
            if (g == 'E' || g == 'D' || k.endsWith("c")) {
                return n < 0.55 ? B.SNOWY_SLOPES : B.FROZEN_PEAKS;
            }
            if (g == 'B') {
                return n < 0.5 ? B.WINDSWEPT_SAVANNA : B.STONY_PEAKS;
            }
            return B.STONY_PEAKS;
        }
        if (e > 2000 && g != 'B') {
            if (g == 'E' || g == 'D') {
                return n < 0.45 ? B.GROVE : B.SNOWY_SLOPES;
            }
            if (g == 'A') {
                return B.SAVANNA_PLATEAU;
            }
            return n < 0.4 ? B.MEADOW : n < 0.7 ? B.WINDSWEPT_FOREST : B.WINDSWEPT_HILLS;
        }

        // Japonsko: tresne v kopcich
        if (lon > 129 && lon < 146 && lat > 31 && lat < 42 && e > 400 && n < 0.5) {
            return B.CHERRY_GROVE;
        }

        boolean americas = lon < -30;
        boolean lowWet = e < 15 && n < 0.25;
        return switch (k) {
            case "Af" -> n < 0.25 ? B.BAMBOO_JUNGLE : B.JUNGLE;
            case "Am" -> n < 0.55 ? B.JUNGLE : B.SPARSE_JUNGLE;
            case "Aw", "As" -> e > 900 ? B.SAVANNA_PLATEAU : n < 0.15 ? B.SPARSE_JUNGLE : B.SAVANNA;
            case "BWh", "BWk" -> americas
                    ? (n < 0.45 ? B.BADLANDS : n < 0.65 ? B.ERODED_BADLANDS : B.DESERT)
                    : B.DESERT;
            case "BSh" -> americas && n < 0.35 ? B.WOODED_BADLANDS : e > 1000 ? B.SAVANNA_PLATEAU : B.SAVANNA;
            case "BSk" -> e > 1500 ? B.WINDSWEPT_HILLS : B.PLAINS;
            case "Cfa" -> lowWet ? B.SWAMP : n < 0.45 ? B.FOREST : n < 0.75 ? B.PLAINS : B.DARK_FOREST;
            case "Cfb" -> n < 0.45 ? B.PLAINS : n < 0.75 ? B.FOREST : n < 0.88 ? B.BIRCH_FOREST : B.DARK_FOREST;
            case "Cfc", "Cwc" -> B.TAIGA;
            case "Csa", "Csb", "Csc" -> n < 0.5 ? B.PLAINS : n < 0.75 ? B.FOREST
                    : n < 0.88 ? B.SUNFLOWER_PLAINS : B.FLOWER_FOREST;
            case "Cwa", "Cwb" -> n < 0.5 ? B.FOREST : B.PLAINS;
            case "Dfa", "Dwa", "Dsa" -> n < 0.5 ? B.FOREST : n < 0.75 ? B.PLAINS : B.BIRCH_FOREST;
            case "Dfb", "Dwb", "Dsb" -> n < 0.35 ? B.FOREST : n < 0.6 ? B.PLAINS : n < 0.78 ? B.BIRCH_FOREST
                    : n < 0.88 ? B.DARK_FOREST : B.TAIGA;
            case "Dfc", "Dwc", "Dsc" -> alat > 63 ? B.SNOWY_TAIGA
                    : n < 0.6 ? B.TAIGA : n < 0.8 ? B.OLD_GROWTH_SPRUCE_TAIGA : B.SNOWY_TAIGA;
            case "Dfd", "Dwd", "Dsd" -> B.SNOWY_TAIGA;
            case "ET" -> B.SNOWY_PLAINS;
            default -> B.PLAINS;
        };
    }

    private static boolean nearSea(EarthData d, int x, int z) {
        int r = 10;
        return d.elevation(x + r, z) < 0 || d.elevation(x - r, z) < 0
                || d.elevation(x, z + r) < 0 || d.elevation(x, z - r) < 0;
    }
}
