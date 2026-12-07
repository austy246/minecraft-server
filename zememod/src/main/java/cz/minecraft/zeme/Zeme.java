package cz.minecraft.zeme;

import com.mojang.serialization.Codec;
import cz.minecraft.zeme.teams.TeamEvents;
import cz.minecraft.zeme.world.EarthBiomeSource;
import cz.minecraft.zeme.world.EarthDensity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;

/** Svet podle mapy Zeme (teren a biomy) a tymy svetadilu. */
@Mod(Zeme.MODID)
public final class Zeme {
    public static final String MODID = "zeme";

    private static final DeferredRegister<Codec<? extends DensityFunction>> DENSITY =
            DeferredRegister.create(Registries.DENSITY_FUNCTION_TYPE, MODID);
    private static final DeferredRegister<Codec<? extends BiomeSource>> BIOME_SOURCES =
            DeferredRegister.create(Registries.BIOME_SOURCE, MODID);

    static {
        DENSITY.register("earth", () -> EarthDensity.CODEC.codec());
        BIOME_SOURCES.register("earth", () -> EarthBiomeSource.CODEC);
    }

    public Zeme() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        DENSITY.register(modBus);
        BIOME_SOURCES.register(modBus);
        MinecraftForge.EVENT_BUS.register(new TeamEvents());
    }
}
