package cz.minecraft.zeme.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.LevelResource;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Admin nastroj: vykresli mapu povrchu (pohled shora) do PNG ve slozce sveta. */
public final class MapRender {

    private MapRender() {
    }

    /**
     * Vykresli ctverec o strane size bloku se stredem x,z. Kazdy pixel = scale bloku.
     * Chunky, ktere jeste neexistuji, se vygeneruji jen do faze terenu (bez stromu a staveb).
     */
    public static Path render(ServerLevel level, int cx, int cz, int size, int scale) throws IOException {
        int px = Math.max(1, size / scale);
        BufferedImage img = new BufferedImage(px, px, BufferedImage.TYPE_INT_RGB);
        int x0 = cx - size / 2;
        int z0 = cz - size / 2;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int iz = 0; iz < px; iz++) {
            for (int ix = 0; ix < px; ix++) {
                int x = x0 + ix * scale;
                int z = z0 + iz * scale;
                ChunkAccess chunk = level.getChunk(x >> 4, z >> 4, ChunkStatus.SURFACE, true);
                int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x & 15, z & 15);
                pos.set(x, y, z);
                var state = chunk.getBlockState(pos);
                if (state.isAir() && y > level.getMinBuildHeight()) {
                    pos.set(x, y - 1, z);
                    state = chunk.getBlockState(pos);
                }
                MapColor mc = state.getMapColor(level, pos);
                int rgb = mc.col;
                // stinovani podle vysky
                float shade = 0.75f + Math.min(0.35f, Math.max(-0.2f, (y - 64) / 300f));
                int r = Math.min(255, (int) (((rgb >> 16) & 255) * shade));
                int g = Math.min(255, (int) (((rgb >> 8) & 255) * shade));
                int b = Math.min(255, (int) ((rgb & 255) * shade));
                img.setRGB(ix, iz, (r << 16) | (g << 8) | b);
            }
        }
        Path dir = level.getServer().getWorldPath(LevelResource.ROOT).resolve("zeme-mapy");
        Files.createDirectories(dir);
        Path out = dir.resolve("mapa_" + cx + "_" + cz + "_" + size + ".png");
        ImageIO.write(img, "png", out.toFile());
        return out;
    }
}
