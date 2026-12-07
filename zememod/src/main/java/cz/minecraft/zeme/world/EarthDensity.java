package cz.minecraft.zeme.world;

import com.mojang.serialization.Codec;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * Nahrada vanilla funkci overworld/offset, factor a jaggedness: tvar terenu bere z mapy Zeme,
 * jeskyne, rudy a aquifery zustavaji vanilla.
 */
public record EarthDensity(Mode mode) implements DensityFunction.SimpleFunction {

    public enum Mode implements StringRepresentable {
        OFFSET("offset"), FACTOR("factor"), JAGGEDNESS("jaggedness");

        public static final Codec<Mode> CODEC = StringRepresentable.fromEnum(Mode::values);
        private final String name;

        Mode(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public static final KeyDispatchDataCodec<EarthDensity> CODEC = KeyDispatchDataCodec.of(
            Mode.CODEC.fieldOf("mode").xmap(EarthDensity::new, EarthDensity::mode));

    @Override
    public double compute(FunctionContext ctx) {
        EarthData d = EarthData.get();
        float e = d.elevation(ctx.blockX(), ctx.blockZ());
        return switch (mode) {
            case OFFSET -> (EarthData.surfaceY(e) - 128.0) / 128.0;
            case FACTOR -> factor(e, d, ctx.blockX(), ctx.blockZ());
            case JAGGEDNESS -> e < 2500 ? 0.0 : Math.min(1.0, (e - 2500) / 3000.0) * 0.35;
        };
    }

    /** Ostrost terenu: rovina = vysoky faktor (hladky povrch), hory = nizsi faktor (vic 3D tvaru). */
    private static double factor(float e, EarthData d, int x, int z) {
        if (e < 0) {
            return 12.0;
        }
        float slope = Math.abs(d.elevation(x + 8, z) - d.elevation(x - 8, z))
                + Math.abs(d.elevation(x, z + 8) - d.elevation(x, z - 8));
        double rough = Math.min(1.0, slope / 1500.0 + Math.max(0, e - 1500) / 4000.0);
        // nizina u more musi zustat nizinou, vyse muze byt teren clenitejsi
        double low = Math.max(0.0, 1.0 - e / 200.0);
        return 7.0 - 3.8 * rough + 5.0 * low;
    }

    @Override
    public double minValue() {
        return mode == Mode.OFFSET ? -1.0 : 0.0;
    }

    @Override
    public double maxValue() {
        return mode == Mode.OFFSET ? 1.5 : 12.0;
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
