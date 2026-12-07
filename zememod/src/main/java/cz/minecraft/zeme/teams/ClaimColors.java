package cz.minecraft.zeme.teams;

import com.mojang.logging.LogUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.fml.ModList;
import org.slf4j.Logger;

import java.lang.reflect.Method;
import java.util.UUID;

/**
 * Barva a jmeno zabraneho uzemi (Open Parties and Claims) podle svetadilu hrace,
 * takze je na mape (M) videt, ktery svetadil ma jake uzemi. Bez modu OPAC nedela nic.
 */
final class ClaimColors {

    private static final Logger LOG = LogUtils.getLogger();
    private static boolean failed;

    private ClaimColors() {
    }

    static void apply(MinecraftServer server, UUID player, Continent c) {
        if (failed || !ModList.get().isLoaded("openpartiesandclaims")) {
            return;
        }
        try {
            Class<?> apiCls = Class.forName("xaero.pac.common.server.api.OpenPACServerAPI");
            Object api = apiCls.getMethod("get", MinecraftServer.class).invoke(null, server);
            Object manager = apiCls.getMethod("getPlayerConfigManager").invoke(api);
            Class<?> managerCls = Class.forName("xaero.pac.common.server.player.config.api.v2.IPlayerConfigManagerAPI");
            Object config = managerCls.getMethod("getLoadedConfig", UUID.class).invoke(manager, player);
            if (config == null) {
                return;
            }
            Class<?> opts = Class.forName("xaero.pac.common.server.player.config.api.v2.PlayerConfigOptions");
            Class<?> spec = Class.forName("xaero.pac.common.server.player.config.api.v2.IPlayerConfigOptionSpecAPI");
            Class<?> cfgCls = Class.forName("xaero.pac.common.server.player.config.api.v2.IPlayerConfigAPI");
            Object color = opts.getField("CLAIMS_COLOR").get(null);
            Object name = opts.getField("CLAIMS_NAME").get(null);
            if (c == null) {
                Method reset = cfgCls.getMethod("tryToReset", spec);
                reset.invoke(config, color);
                reset.invoke(config, name);
            } else {
                Method set = cfgCls.getMethod("tryToSet", spec, Object.class);
                Integer rgb = c.color.getColor();
                set.invoke(config, color, rgb == null ? 0xFFFFFF : rgb);
                set.invoke(config, name, c.display);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            failed = true;
            LOG.warn("Nelze nastavit barvu uzemi v Open Parties and Claims", e);
        }
    }
}
