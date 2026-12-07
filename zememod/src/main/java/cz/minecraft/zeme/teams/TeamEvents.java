package cz.minecraft.zeme.teams;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import cz.minecraft.zeme.world.MapRender;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.CommandEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.Arrays;
import java.util.Locale;

/** Udalosti a prikazy: zamrznuti hracu, /join team, /king, /zeme start|lobby. */
public final class TeamEvents {

    private int tick;

    @SubscribeEvent
    public void onServerStarted(ServerStartedEvent e) {
        Teams.init(e.getServer());
    }

    @SubscribeEvent
    public void onServerStopped(ServerStoppedEvent e) {
        Teams.shutdown();
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        tick++;
        if (tick % 100 == 0) {
            Teams.remindFrozen();
        }
        if (tick % 1200 == 0) {
            Teams.checkPeriod();
        }
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && e.player instanceof ServerPlayer p) {
            Teams.tickPlayer(p);
        }
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            Teams.playerJoined(p);
        }
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            Teams.playerLeft(p);
        }
    }

    // --- zamrzly hrac nemuze nic delat ---

    private static boolean frozen(Player p) {
        return p instanceof ServerPlayer sp && Teams.frozen(sp);
    }

    @SubscribeEvent
    public void onInteract(PlayerInteractEvent e) {
        if (e.isCancelable() && frozen(e.getEntity())) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onBreak(BlockEvent.BreakEvent e) {
        if (frozen(e.getPlayer())) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onPlace(BlockEvent.EntityPlaceEvent e) {
        if (e.getEntity() instanceof Player p && frozen(p)) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onToss(ItemTossEvent e) {
        Player p = e.getPlayer();
        if (frozen(p)) {
            e.setCanceled(true);
            p.getInventory().add(e.getEntity().getItem().copy());
        }
    }

    @SubscribeEvent
    public void onPickup(EntityItemPickupEvent e) {
        if (frozen(e.getEntity())) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onContainer(PlayerContainerEvent.Open e) {
        if (frozen(e.getEntity()) && !(e.getContainer() instanceof KingMenu)) {
            e.getEntity().closeContainer();
        }
    }

    @SubscribeEvent
    public void onAttack(AttackEntityEvent e) {
        if (frozen(e.getEntity())) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onHurt(LivingAttackEvent e) {
        if (e.getEntity() instanceof Player p && frozen(p)) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onCommand(CommandEvent e) {
        CommandSourceStack src = e.getParseResults().getContext().getSource();
        if (!(src.getEntity() instanceof ServerPlayer p) || !Teams.frozen(p) || src.hasPermission(2)) {
            return;
        }
        String cmd = e.getParseResults().getReader().getString().trim();
        String root = cmd.split(" ")[0].toLowerCase(Locale.ROOT);
        if (root.startsWith("/")) {
            root = root.substring(1);
        }
        if (!root.equals("join") && !root.equals("king")) {
            e.setCanceled(true);
            p.sendSystemMessage(Component.literal(Teams.started()
                    ? "Nejdřív si vyber světadíl: /join team" : "Hra ještě nezačala. Zatím si vyber tým: /join team")
                    .withStyle(ChatFormatting.RED));
        }
    }

    // --- prikazy ---

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent e) {
        CommandDispatcher<CommandSourceStack> d = e.getDispatcher();

        d.register(Commands.literal("join")
                .then(Commands.literal("team")
                        .executes(ctx -> {
                            Teams.showTeams(ctx.getSource().getPlayerOrException());
                            return 1;
                        })
                        .then(Commands.argument("svetadil", StringArgumentType.greedyString())
                                .suggests((ctx, b) -> SharedSuggestionProvider.suggest(
                                        Arrays.stream(Continent.values()).map(c -> c.id), b))
                                .executes(ctx -> {
                                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                                    Continent c = Continent.parse(StringArgumentType.getString(ctx, "svetadil"));
                                    if (c == null) {
                                        p.sendSystemMessage(Component.literal(
                                                "Takový světadíl neexistuje. Klikni na jeden ze seznamu:")
                                                .withStyle(ChatFormatting.RED));
                                        Teams.showTeams(p);
                                        return 0;
                                    }
                                    Component err = Teams.join(p, c);
                                    if (err != null) {
                                        p.sendSystemMessage(err);
                                        return 0;
                                    }
                                    return 1;
                                }))));

        d.register(Commands.literal("king").executes(ctx -> {
            ServerPlayer p = ctx.getSource().getPlayerOrException();
            Continent c = Teams.teamOf(p.getUUID());
            if (c == null) {
                p.sendSystemMessage(Component.literal("Nejdřív si vyber světadíl (/join team).")
                        .withStyle(ChatFormatting.RED));
                return 0;
            }
            if (!Teams.kingVotingOpen()) {
                p.sendSystemMessage(Component.literal("Hlasování o králi je možné od " + Teams.KING_FROM_DAY
                        + ". dne v měsíci.").withStyle(ChatFormatting.RED));
                return 0;
            }
            KingMenu.open(p, c);
            return 1;
        }));

        d.register(Commands.literal("zeme")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("start").executes(ctx -> {
                    Teams.start();
                    ctx.getSource().sendSuccess(() -> Component.literal("Hra spuštěna."), true);
                    return 1;
                }))
                .then(Commands.literal("lobby").executes(ctx -> {
                    Teams.lobby();
                    ctx.getSource().sendSuccess(() -> Component.literal("Server čeká na start."), true);
                    return 1;
                }))
                .then(Commands.literal("mapa")
                        .then(Commands.argument("x", IntegerArgumentType.integer())
                                .then(Commands.argument("z", IntegerArgumentType.integer())
                                        .then(Commands.argument("velikost", IntegerArgumentType.integer(16, 20000))
                                                .then(Commands.argument("meritko", IntegerArgumentType.integer(1, 64))
                                                        .executes(ctx -> {
                                                            try {
                                                                var out = MapRender.render(ctx.getSource().getServer().overworld(),
                                                                        IntegerArgumentType.getInteger(ctx, "x"),
                                                                        IntegerArgumentType.getInteger(ctx, "z"),
                                                                        IntegerArgumentType.getInteger(ctx, "velikost"),
                                                                        IntegerArgumentType.getInteger(ctx, "meritko"));
                                                                ctx.getSource().sendSuccess(() -> Component.literal("Mapa: " + out), false);
                                                                return 1;
                                                            } catch (java.io.IOException ex) {
                                                                ctx.getSource().sendFailure(Component.literal(ex.toString()));
                                                                return 0;
                                                            }
                                                        })))))));
    }
}
