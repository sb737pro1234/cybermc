package me.sbpro.dimensionlock.menu;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

import me.sbpro.dimensionlock.Messages;
import me.sbpro.dimensionlock.SBProDimensionLock;
import me.sbpro.dimensionlock.dimension.Dimension;
import me.sbpro.dimensionlock.dimension.DimensionManager;

/** /dimensions admin — 27 slots: Overworld (11), Nether (13), End (15), bossbar toggle (22). */
public final class AdminMenu extends Menu {

    private static final int OVERWORLD = 11, NETHER = 13, END = 15, BOSSBARS = 22;

    public AdminMenu(SBProDimensionLock plugin) {
        super(plugin, 27, Messages.ADMIN_TITLE);
    }

    @Override
    public boolean liveRefresh() {
        return true;
    }

    @Override
    public void render(Player viewer) {
        DimensionManager dimensions = plugin.dimensions();
        fill();

        for (Dimension dimension : Dimension.values()) {
            boolean locked = dimensions.isLocked(dimension);
            inventory.setItem(slot(dimension), item(dimension.icon(), Messages.dimensionName(dimension),
                    Messages.dimensionLore(locked, dimensions.unlockAt(dimension), true), locked));
        }

        boolean bars = dimensions.bossBarsEnabled();
        inventory.setItem(BOSSBARS, item(bars ? Material.LIME_DYE : Material.GRAY_DYE, Messages.bossBarsName(bars), Messages.BOSSBARS_LORE));
    }

    private static int slot(Dimension dimension) {
        return switch (dimension) {
            case OVERWORLD -> OVERWORLD;
            case NETHER -> NETHER;
            case END -> END;
        };
    }

    @Override
    public void click(Player player, int slot, ClickType click) {
        Dimension dimension = switch (slot) {
            case OVERWORLD -> Dimension.OVERWORLD;
            case NETHER -> Dimension.NETHER;
            case END -> Dimension.END;
            default -> null;
        };

        if (dimension != null) {
            player.playSound(Messages.SOUND_CLICK);
            later(() -> new DimensionMenu(plugin, dimension).open(player));
            return;
        }

        if (slot == BOSSBARS) {
            boolean enabled = !plugin.dimensions().bossBarsEnabled();
            plugin.dimensions().setBossBars(enabled);
            player.sendMessage(Messages.bossBarsToggled(enabled));
            player.playSound(Messages.SOUND_CLICK);
            render(player);
        }
    }
}
