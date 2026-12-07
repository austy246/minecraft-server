package cz.minecraft.zeme.teams;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Data ulozena ve svete (data/zeme.dat): start hry, tymy, hlasy a kralove. */
public final class ZemeSavedData extends SavedData {

    public static final String NAME = "zeme";

    boolean started;
    String period;
    final Map<UUID, Continent> teams = new HashMap<>();
    final Map<UUID, String> names = new HashMap<>();
    final Map<UUID, UUID> votes = new HashMap<>();
    final Map<Continent, UUID> kings = new EnumMap<>(Continent.class);

    public static ZemeSavedData load(CompoundTag tag) {
        ZemeSavedData d = new ZemeSavedData();
        d.started = tag.getBoolean("started");
        d.period = tag.contains("period") ? tag.getString("period") : null;
        CompoundTag t = tag.getCompound("teams");
        for (String k : t.getAllKeys()) {
            Continent c = Continent.parse(t.getString(k));
            if (c != null) {
                d.teams.put(UUID.fromString(k), c);
            }
        }
        CompoundTag n = tag.getCompound("names");
        for (String k : n.getAllKeys()) {
            d.names.put(UUID.fromString(k), n.getString(k));
        }
        CompoundTag v = tag.getCompound("votes");
        for (String k : v.getAllKeys()) {
            d.votes.put(UUID.fromString(k), UUID.fromString(v.getString(k)));
        }
        CompoundTag kg = tag.getCompound("kings");
        for (String k : kg.getAllKeys()) {
            Continent c = Continent.parse(k);
            if (c != null) {
                d.kings.put(c, UUID.fromString(kg.getString(k)));
            }
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putBoolean("started", started);
        if (period != null) {
            tag.putString("period", period);
        }
        CompoundTag t = new CompoundTag();
        teams.forEach((u, c) -> t.putString(u.toString(), c.id));
        tag.put("teams", t);
        CompoundTag n = new CompoundTag();
        names.forEach((u, s) -> n.putString(u.toString(), s));
        tag.put("names", n);
        CompoundTag v = new CompoundTag();
        votes.forEach((a, b) -> v.putString(a.toString(), b.toString()));
        tag.put("votes", v);
        CompoundTag kg = new CompoundTag();
        kings.forEach((c, u) -> kg.putString(c.id, u.toString()));
        tag.put("kings", kg);
        return tag;
    }

    Set<UUID> members(Continent c) {
        Set<UUID> out = new LinkedHashSet<>();
        teams.forEach((u, t) -> {
            if (t == c) {
                out.add(u);
            }
        });
        return out;
    }

    /** Mesicni reset: tymy, hlasy a kralove (jmena a start zustavaji). */
    void resetMonth() {
        teams.clear();
        votes.clear();
        kings.clear();
    }
}
