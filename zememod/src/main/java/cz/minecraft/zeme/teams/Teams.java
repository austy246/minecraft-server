package cz.minecraft.zeme.teams;

import cz.minecraft.zeme.world.EarthData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** Logika tymu (svetadilu), krale, mesicniho resetu a cekani na start hry. */
public final class Teams {

    public static final ZoneId ZONE = ZoneId.of("Europe/Prague");
    /** Krale lze volit od 4. dne v mesici. */
    public static final int KING_FROM_DAY = 4;
    /** Spawn: Praha. */
    public static final double SPAWN_LAT = 50.08;
    public static final double SPAWN_LON = 14.42;
    /** Border pred startem hry (bloky). */
    public static final int LOBBY_BORDER = 20;

    private static MinecraftServer server;
    /** Kotva zamrzlych hracu: kam se vraci, kdyz se pohnou. */
    private static final Map<UUID, Vec3> anchors = new HashMap<>();

    private Teams() {
    }

    // --- stav ---

    public static void init(MinecraftServer s) {
        server = s;
        anchors.clear();
        checkPeriod();
        if (!data().started) {
            setupLobby();
        }
    }

    public static void shutdown() {
        server = null;
        anchors.clear();
    }

    public static ZemeSavedData data() {
        return server.overworld().getDataStorage()
                .computeIfAbsent(ZemeSavedData::load, ZemeSavedData::new, ZemeSavedData.NAME);
    }

    private static void save() {
        data().setDirty();
    }

    public static boolean started() {
        return data().started;
    }

    public static Continent teamOf(UUID u) {
        return data().teams.get(u);
    }

    /** Hrac se nemuze hybat: hra jeste nezacala nebo nema tym. Kreativ a spectator jsou vyjimka. */
    public static boolean frozen(ServerPlayer p) {
        GameType mode = p.gameMode.getGameModeForPlayer();
        if (mode == GameType.CREATIVE || mode == GameType.SPECTATOR) {
            return false;
        }
        return !started() || teamOf(p.getUUID()) == null;
    }

    public static boolean kingVotingOpen() {
        return LocalDate.now(ZONE).getDayOfMonth() >= KING_FROM_DAY;
    }

    public static String nameOf(UUID u) {
        ServerPlayer online = server.getPlayerList().getPlayer(u);
        if (online != null) {
            return online.getGameProfile().getName();
        }
        String n = data().names.get(u);
        return n != null ? n : u.toString().substring(0, 8);
    }

    public static MutableComponent teamName(Continent c) {
        return Component.literal(c.display).withStyle(c.color);
    }

    private static void broadcast(Component msg) {
        server.getPlayerList().broadcastSystemMessage(msg, false);
    }

    // --- spawn, lobby a start ---

    /** Spawn v Praze, border 20x20 kolem nej. */
    public static void setupLobby() {
        ServerLevel level = server.overworld();
        BlockPos spawn = pragueSpawn(level);
        level.setDefaultSpawnPos(spawn, 0f);
        level.getGameRules().getRule(GameRules.RULE_SPAWN_RADIUS).set(0, server);
        WorldBorder border = level.getWorldBorder();
        border.setCenter(spawn.getX() + 0.5, spawn.getZ() + 0.5);
        border.setSize(LOBBY_BORDER);
    }

    private static BlockPos pragueSpawn(ServerLevel level) {
        EarthData earth = EarthData.get();
        int x = (int) Math.round(earth.blockX(SPAWN_LON));
        int z = (int) Math.round(earth.blockZ(SPAWN_LAT));
        level.getChunk(x >> 4, z >> 4);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        return new BlockPos(x, y, z);
    }

    /** Spusti hru: border na celou mapu, hraci s tymem se muzou hybat. */
    public static void start() {
        ServerLevel level = server.overworld();
        EarthData earth = EarthData.get();
        WorldBorder border = level.getWorldBorder();
        double centerZ = (earth.blockZ(85) + earth.blockZ(-60)) / 2.0;
        border.setCenter(0.5, centerZ);
        border.setSize(earth.worldWidth());
        level.getGameRules().getRule(GameRules.RULE_SPAWN_RADIUS).set(10, server);
        data().started = true;
        save();
        anchors.clear();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            title(p, Component.literal("Start!").withStyle(ChatFormatting.GOLD),
                    Component.literal("Hra začala, hodně štěstí").withStyle(ChatFormatting.YELLOW), 60);
            if (teamOf(p.getUUID()) == null) {
                promptTeam(p);
            }
        }
        broadcast(Component.literal("Hra začala! Border je otevřený na celou mapu Země.")
                .withStyle(ChatFormatting.GOLD));
    }

    /** Vrati server do cekani na start (border 20x20, nikdo se nehybe). */
    public static void lobby() {
        data().started = false;
        save();
        setupLobby();
        BlockPos spawn = server.overworld().getSharedSpawnPos();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            p.teleportTo(server.overworld(), spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5,
                    p.getYRot(), p.getXRot());
        }
        anchors.clear();
        broadcast(Component.literal("Server čeká na start.").withStyle(ChatFormatting.GOLD));
    }

    // --- hraci ---

    public static void playerJoined(ServerPlayer p) {
        data().names.put(p.getUUID(), p.getGameProfile().getName());
        save();
        applyScoreboard(p);
        if (!started()) {
            p.sendSystemMessage(Component.literal("Server čeká na start. Zatím si vyber tým: ")
                    .withStyle(ChatFormatting.GOLD)
                    .append(Component.literal("/join team").withStyle(ChatFormatting.YELLOW)));
            showTeams(p);
        } else if (teamOf(p.getUUID()) == null) {
            promptTeam(p);
        }
    }

    public static void playerLeft(ServerPlayer p) {
        anchors.remove(p.getUUID());
    }

    /** Kazdy tick: zamrzly hrac se vrati na kotvu (padat muze). */
    public static void tickPlayer(ServerPlayer p) {
        if (!frozen(p)) {
            anchors.remove(p.getUUID());
            return;
        }
        Vec3 pos = p.position();
        Vec3 a = anchors.get(p.getUUID());
        if (a == null) {
            anchors.put(p.getUUID(), pos);
            return;
        }
        if (pos.y < a.y) {
            a = new Vec3(a.x, pos.y, a.z);
            anchors.put(p.getUUID(), a);
        }
        double dx = pos.x - a.x;
        double dz = pos.z - a.z;
        if (dx * dx + dz * dz > 0.0025 || pos.y > a.y + 0.6) {
            p.connection.teleport(a.x, a.y, a.z, p.getYRot(), p.getXRot());
        }
    }

    /** Kazdych 5 s pripomene zamrzlym hracum, co maji udelat. */
    public static void remindFrozen() {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (!frozen(p)) {
                continue;
            }
            if (teamOf(p.getUUID()) == null) {
                title(p, Component.literal("Vyber si tým").withStyle(ChatFormatting.GOLD),
                        Component.literal("/join team <světadíl>").withStyle(ChatFormatting.GRAY), 120);
            } else if (!started()) {
                Continent c = teamOf(p.getUUID());
                title(p, Component.literal("Čekáme na start").withStyle(ChatFormatting.GOLD),
                        Component.literal("Tvůj tým: ").withStyle(ChatFormatting.GRAY).append(teamName(c)), 120);
            }
        }
    }

    private static void title(ServerPlayer p, Component title, Component sub, int stay) {
        p.connection.send(new ClientboundSetTitlesAnimationPacket(0, stay, 10));
        p.connection.send(new ClientboundSetSubtitleTextPacket(sub));
        p.connection.send(new ClientboundSetTitleTextPacket(title));
    }

    // --- mesicni reset ---

    public static void checkPeriod() {
        ZemeSavedData d = data();
        String now = YearMonth.now(ZONE).toString();
        if (now.equals(d.period)) {
            return;
        }
        boolean first = d.period == null;
        d.resetMonth();
        d.period = now;
        save();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            applyScoreboard(p);
            if (!first) {
                promptTeam(p);
            }
        }
        if (!first) {
            broadcast(Component.literal("Nový měsíc! Týmy, hlasy a králové byli resetováni. "
                    + "Vyber si světadíl příkazem /join team.").withStyle(ChatFormatting.GOLD));
        }
    }

    // --- tymy ---

    public static void promptTeam(ServerPlayer p) {
        p.sendSystemMessage(Component.literal("Vyber si světadíl, jinak nemůžeš hrát: ")
                .withStyle(ChatFormatting.GOLD)
                .append(Component.literal("/join team").withStyle(ChatFormatting.YELLOW)));
        showTeams(p);
    }

    public static void showTeams(ServerPlayer p) {
        p.sendSystemMessage(Component.literal("Světadíly (klikni pro vstup):").withStyle(ChatFormatting.GOLD));
        for (Continent c : Continent.values()) {
            List<String> names = new ArrayList<>();
            for (UUID u : data().members(c)) {
                names.add(nameOf(u));
            }
            names.sort(String.CASE_INSENSITIVE_ORDER);
            MutableComponent line = Component.literal("• " + c.display)
                    .withStyle(s -> s.withColor(c.color).withBold(true)
                            .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/join team " + c.id)))
                    .append(Component.literal(" (" + names.size() + "): ")
                            .withStyle(s -> s.withColor(ChatFormatting.GRAY).withBold(false)))
                    .append(Component.literal(names.isEmpty() ? "nikdo" : String.join(", ", names))
                            .withStyle(s -> s.withColor(ChatFormatting.WHITE).withBold(false)));
            p.sendSystemMessage(line);
        }
    }

    /** Vstup do tymu. Vraci chybovou zpravu, nebo null pri uspechu. */
    public static Component join(ServerPlayer p, Continent c) {
        Continent already = teamOf(p.getUUID());
        if (already != null) {
            return Component.literal("Už jsi ve světadílu ").withStyle(ChatFormatting.RED)
                    .append(teamName(already))
                    .append(Component.literal(" do konce měsíce.").withStyle(ChatFormatting.RED));
        }
        data().teams.put(p.getUUID(), c);
        data().votes.remove(p.getUUID());
        save();
        applyScoreboard(p);
        recomputeKing(c);
        broadcast(Component.literal(p.getGameProfile().getName()).withStyle(c.color)
                .append(Component.literal(" se přidal ke světadílu ").withStyle(ChatFormatting.GRAY))
                .append(teamName(c)).append(Component.literal(".").withStyle(ChatFormatting.GRAY)));
        return null;
    }

    private static PlayerTeam scoreTeam(Scoreboard sb, String name, Component prefix, ChatFormatting color) {
        PlayerTeam t = sb.getPlayerTeam(name);
        if (t == null) {
            t = sb.addPlayerTeam(name);
        }
        t.setColor(color);
        t.setPlayerPrefix(prefix);
        t.setAllowFriendlyFire(true);
        return t;
    }

    /** Jmeno v tabu a nad hlavou: [Svetadil] nebo [👑 Svetadil] pro krale. */
    public static void applyScoreboard(ServerPlayer p) {
        Scoreboard sb = server.getScoreboard();
        String name = p.getScoreboardName();
        Continent c = teamOf(p.getUUID());
        ClaimColors.apply(server, p.getUUID(), c);
        PlayerTeam target = null;
        if (c != null) {
            boolean king = p.getUUID().equals(data().kings.get(c));
            target = king
                    ? scoreTeam(sb, "zk_" + c.id, Component.literal("[👑 " + c.display + "] ").withStyle(c.color), c.color)
                    : scoreTeam(sb, "zm_" + c.id, Component.literal("[" + c.display + "] ").withStyle(c.color), c.color);
        }
        PlayerTeam current = sb.getPlayersTeam(name);
        if (current == target) {
            return;
        }
        if (current != null && (current.getName().startsWith("zm_") || current.getName().startsWith("zk_"))) {
            sb.removePlayerFromTeam(name, current);
        }
        if (target != null) {
            sb.addPlayerToTeam(name, target);
        }
    }

    // --- kral ---

    public static Map<UUID, Integer> voteCounts(Continent c) {
        Set<UUID> members = data().members(c);
        Map<UUID, Integer> counts = new HashMap<>();
        for (UUID voter : members) {
            UUID cand = data().votes.get(voter);
            if (cand != null && members.contains(cand)) {
                counts.merge(cand, 1, Integer::sum);
            }
        }
        return counts;
    }

    public static void vote(ServerPlayer voter, UUID candidate) {
        data().votes.put(voter.getUUID(), candidate);
        save();
        Continent c = teamOf(voter.getUUID());
        if (c != null) {
            recomputeKing(c);
        }
    }

    public static UUID king(Continent c) {
        return data().kings.get(c);
    }

    public static void recomputeKing(Continent c) {
        Set<UUID> members = data().members(c);
        Map<UUID, Integer> counts = voteCounts(c);
        UUID current = data().kings.get(c);
        if (current != null && !members.contains(current)) {
            current = null;
        }
        UUID newKing = null;
        if (!counts.isEmpty()) {
            int max = Collections.max(counts.values());
            List<UUID> top = new ArrayList<>();
            counts.forEach((u, n) -> {
                if (n == max) {
                    top.add(u);
                }
            });
            if (current != null && top.contains(current)) {
                newKing = current;
            } else {
                top.sort(Comparator.comparing(u -> nameOf(u).toLowerCase(Locale.ROOT)));
                newKing = top.get(0);
            }
        }
        UUID oldKing = data().kings.get(c);
        if (Objects.equals(newKing, oldKing)) {
            return;
        }
        if (newKing == null) {
            data().kings.remove(c);
        } else {
            data().kings.put(c, newKing);
        }
        save();
        for (UUID u : new UUID[]{oldKing, newKing}) {
            ServerPlayer online = u == null ? null : server.getPlayerList().getPlayer(u);
            if (online != null) {
                applyScoreboard(online);
            }
        }
        if (newKing != null) {
            broadcast(Component.literal("👑 ").withStyle(ChatFormatting.GOLD)
                    .append(Component.literal(nameOf(newKing)).withStyle(c.color))
                    .append(Component.literal(" je novým králem světadílu ").withStyle(ChatFormatting.GOLD))
                    .append(teamName(c)).append(Component.literal("!").withStyle(ChatFormatting.GOLD)));
        }
    }
}
