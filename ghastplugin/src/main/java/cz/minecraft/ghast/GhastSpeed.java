package cz.minecraft.ghast;

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Entity;
import org.bukkit.entity.HappyGhast;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

/** Happy Ghasty (vcetne tech, co se nactou pozdeji) maji dvojnasobnou rychlost. */
public final class GhastSpeed extends JavaPlugin implements Listener {

    private static final double MULTIPLIER = 2.0;
    private NamespacedKey key;

    @Override
    public void onEnable() {
        key = new NamespacedKey(this, "double_speed");
        getServer().getPluginManager().registerEvents(this, this);
        for (World w : getServer().getWorlds()) {
            w.getEntitiesByClass(HappyGhast.class).forEach(this::apply);
        }
    }

    @EventHandler
    public void onAdd(EntityAddToWorldEvent e) {
        if (e.getEntity() instanceof HappyGhast g) {
            apply(g);
        }
    }

    private void apply(Entity e) {
        if (!(e instanceof HappyGhast g)) {
            return;
        }
        for (Attribute a : new Attribute[]{Attribute.FLYING_SPEED, Attribute.MOVEMENT_SPEED}) {
            AttributeInstance inst = g.getAttribute(a);
            if (inst == null || inst.getModifier(key) != null) {
                continue;
            }
            // ADD_SCALAR s hodnotou (nasobek - 1): zakladni hodnota x nasobek
            inst.addModifier(new AttributeModifier(key, MULTIPLIER - 1.0,
                    AttributeModifier.Operation.ADD_SCALAR));
        }
    }
}
