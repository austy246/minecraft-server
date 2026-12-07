package cz.minecraft.zeme.world;

import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.GZIPInputStream;

/**
 * Vyskova a klimaticka mapa Zeme (config/zeme/earth.bin.gz, vyrabi ji tools/build_earth.py).
 * Svet je ve valcovem zobrazeni: x = lon * worldWidth / 360, z = -lat * worldWidth / 360.
 */
public final class EarthData {

    private static final Logger LOG = LogUtils.getLogger();
    private static volatile EarthData instance;

    /** Hloubka oceanu mimo mapu (v metrech). */
    private static final float OUTSIDE = -4000f;

    final int cols;
    final int rows;
    final int step;
    final int x0;
    final int z0;
    private final short[] height;
    final int kCols;
    final int kRows;
    private final byte[] koppen;
    final String[] koppenNames;

    private EarthData(int cols, int rows, int step, int x0, int z0, short[] height,
                      int kCols, int kRows, byte[] koppen, String[] koppenNames) {
        this.cols = cols;
        this.rows = rows;
        this.step = step;
        this.x0 = x0;
        this.z0 = z0;
        this.height = height;
        this.kCols = kCols;
        this.kRows = kRows;
        this.koppen = koppen;
        this.koppenNames = koppenNames;
    }

    public static EarthData get() {
        EarthData d = instance;
        if (d == null) {
            synchronized (EarthData.class) {
                d = instance;
                if (d == null) {
                    d = load(FMLPaths.CONFIGDIR.get().resolve("zeme").resolve("earth.bin.gz"));
                    instance = d;
                }
            }
        }
        return d;
    }

    private static EarthData load(Path file) {
        if (!Files.exists(file)) {
            throw new IllegalStateException("Chybi mapa Zeme: " + file
                    + " (vyrob ji pomoci zememod/tools/build_earth.py)");
        }
        try (InputStream raw = Files.newInputStream(file);
             DataInputStream in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(raw), 1 << 16))) {
            byte[] magic = new byte[4];
            in.readFully(magic);
            if (!"ZEME".equals(new String(magic))) {
                throw new IOException("Neplatny soubor mapy");
            }
            int version = in.readInt();
            if (version != 1) {
                throw new IOException("Nepodporovana verze mapy " + version);
            }
            int cols = in.readInt();
            int rows = in.readInt();
            int step = in.readInt();
            int x0 = in.readInt();
            int z0 = in.readInt();
            short[] h = new short[cols * rows];
            for (int i = 0; i < h.length; i++) {
                h[i] = in.readShort();
            }
            int kc = in.readInt();
            int kr = in.readInt();
            byte[] k = new byte[kc * kr];
            in.readFully(k);
            byte[] names = new byte[in.readInt()];
            in.readFully(names);
            String[] kn = new String(names).split(",", -1);
            LOG.info("Mapa Zeme nactena: {}x{} vzorku po {} blocich, pocatek {},{}", cols, rows, step, x0, z0);
            return new EarthData(cols, rows, step, x0, z0, h, kc, kr, k, kn);
        } catch (IOException e) {
            throw new IllegalStateException("Nelze nacist mapu Zeme " + file, e);
        }
    }

    private float sample(int i, int j) {
        if (i < 0 || j < 0 || i >= cols || j >= rows) {
            return OUTSIDE;
        }
        return height[j * cols + i];
    }

    /** Nadmorska vyska v metrech v bode bloku (bilinearni interpolace). */
    public float elevation(double x, double z) {
        double fx = (x - x0) / step - 0.5;
        double fz = (z - z0) / step - 0.5;
        int i = (int) Math.floor(fx);
        int j = (int) Math.floor(fz);
        float tx = (float) (fx - i);
        float tz = (float) (fz - j);
        float a = sample(i, j) + (sample(i + 1, j) - sample(i, j)) * tx;
        float b = sample(i, j + 1) + (sample(i + 1, j + 1) - sample(i, j + 1)) * tx;
        return a + (b - a) * tz;
    }

    public int worldWidth() {
        return cols * step;
    }

    public double longitude(double x) {
        return x * 360.0 / worldWidth();
    }

    public double latitude(double z) {
        return -z * 360.0 / worldWidth();
    }

    public double blockX(double lon) {
        return lon * worldWidth() / 360.0;
    }

    public double blockZ(double lat) {
        return -lat * worldWidth() / 360.0;
    }

    /** Klimaticka trida Koppen (napr. "Cfb") v danem miste, mimo mapu "". */
    public String koppen(double lon, double lat) {
        int c = (int) Math.floor((lon + 180.0) / 360.0 * kCols);
        int r = (int) Math.floor((90.0 - lat) / 180.0 * kRows);
        c = Math.floorMod(c, kCols);
        if (r < 0 || r >= kRows) {
            return "EF";
        }
        int v = koppen[r * kCols + c] & 0xFF;
        return v < koppenNames.length ? koppenNames[v] : "";
    }

    /** Vyska povrchu v Minecraftu (Y) pro nadmorskou vysku v metrech. */
    public static double surfaceY(float elevation) {
        if (elevation >= 0) {
            return 64.5 + 142.0 * Math.pow(Math.min(elevation, 9000f) / 9000.0, 0.7);
        }
        // i melke more musi byt dost pod hladinou (63), jinak ho terenni sum zmeni v ostrovy
        double d = Math.pow(Math.min(-elevation, 8000f) / 6000.0, 0.55);
        return 57.0 - 42.0 * d;
    }
}
