package cz.minecraft.zeme.teams;

import com.mojang.authlib.GameProfile;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Menu /king: hlavy clenu tveho svetadilu, kliknutim hlasujes pro krale. Hlas lze kdykoli zmenit. */
public final class KingMenu extends ChestMenu {

    private static final MenuType<?>[] TYPES = {MenuType.GENERIC_9x1, MenuType.GENERIC_9x2, MenuType.GENERIC_9x3,
            MenuType.GENERIC_9x4, MenuType.GENERIC_9x5, MenuType.GENERIC_9x6};

    private final Continent team;
    private final ServerPlayer viewer;
    private final SimpleContainer box;
    private final List<UUID> slots = new ArrayList<>();

    private KingMenu(int id, Inventory inv, int rows, Continent team, ServerPlayer viewer, SimpleContainer box) {
        super(TYPES[rows - 1], id, inv, box, rows);
        this.team = team;
        this.viewer = viewer;
        this.box = box;
        fill();
    }

    public static void open(ServerPlayer p, Continent team) {
        int members = Teams.data().members(team).size();
        int rows = Math.max(1, Math.min(6, (members + 8) / 9));
        p.openMenu(new SimpleMenuProvider(
                (id, inv, pl) -> new KingMenu(id, inv, rows, team, p, new SimpleContainer(rows * 9)),
                Component.literal("Král: " + team.display).withStyle(team.color)));
    }

    private void fill() {
        List<UUID> sorted = new ArrayList<>(Teams.data().members(team));
        sorted.sort(Comparator.comparing(u -> Teams.nameOf(u).toLowerCase(Locale.ROOT)));
        Map<UUID, Integer> counts = Teams.voteCounts(team);
        UUID myVote = Teams.data().votes.get(viewer.getUUID());
        UUID king = Teams.king(team);

        slots.clear();
        box.clearContent();
        for (int i = 0; i < sorted.size() && i < box.getContainerSize(); i++) {
            UUID u = sorted.get(i);
            slots.add(u);
            String name = Teams.nameOf(u);
            ItemStack head = new ItemStack(Items.PLAYER_HEAD);
            head.getOrCreateTag().put("SkullOwner", NbtUtils.writeGameProfile(new CompoundTag(), new GameProfile(u, name)));
            head.setHoverName(Component.literal(name)
                    .withStyle(s -> s.withColor(team.color).withBold(true).withItalic(false)));
            List<Component> lore = new ArrayList<>();
            lore.add(Component.literal("Hlasy: " + counts.getOrDefault(u, 0))
                    .withStyle(s -> s.withColor(ChatFormatting.GRAY).withItalic(false)));
            if (u.equals(king)) {
                lore.add(Component.literal("👑 Současný král")
                        .withStyle(s -> s.withColor(ChatFormatting.GOLD).withItalic(false)));
            }
            if (u.equals(myVote)) {
                lore.add(Component.literal("✔ Tvůj hlas")
                        .withStyle(s -> s.withColor(ChatFormatting.GREEN).withItalic(false)));
            } else {
                lore.add(Component.literal("Klikni pro hlas")
                        .withStyle(s -> s.withColor(ChatFormatting.YELLOW).withItalic(false)));
            }
            ListTag loreTag = new ListTag();
            for (Component c : lore) {
                loreTag.add(StringTag.valueOf(Component.Serializer.toJson(c)));
            }
            head.getOrCreateTagElement("display").put("Lore", loreTag);
            box.setItem(i, head);
        }
    }

    @Override
    public void clicked(int slot, int button, ClickType type, Player player) {
        if (player == viewer && type == ClickType.PICKUP && slot >= 0 && slot < slots.size()
                && Teams.teamOf(viewer.getUUID()) == team && Teams.kingVotingOpen()) {
            UUID candidate = slots.get(slot);
            Teams.vote(viewer, candidate);
            viewer.playNotifySound(SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.MASTER, 1f, 1f);
            viewer.sendSystemMessage(Component.literal("Hlasuješ pro ").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(Teams.nameOf(candidate)).withStyle(team.color)));
            fill();
        }
        // predmety se v menu nesmi hybat
        sendAllDataToRemote();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }
}
