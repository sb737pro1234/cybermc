package me.sbpro.dimensionlock.menu;

import java.time.Instant;
import java.util.List;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

import me.sbpro.dimensionlock.Messages;
import me.sbpro.dimensionlock.SBProDimensionLock;
import me.sbpro.dimensionlock.dimension.Dimension;
import me.sbpro.dimensionlock.dimension.DimensionManager;

/** One dimension — 27 slots: info (4), lock/unlock (11), set unlock time (13), remove timer (15), back (18). */
public final class DimensionMenu extends Menu {

    private static final int INFO = 4, LOCK = 11, TIMER = 13, CLEAR_TIMER = 15, BACK = 18;

    private final Dimension dimension;

    public DimensionMenu(SBProDimensionLock plugin, Dimension dimension) {
        super(plugin, 27, Messages.dimensionTitle(dimension));
        this.dimension = dimension;
    }

    @Override
    public boolean liveRefresh() {
        return true;
    }

    @Override
    public void render(Player viewer) {
        DimensionManager dimensions = plugin.dimensions();
        boolean locked = dimensions.isLocked(dimension);
        Instant unlockAt = dimensions.unlockAt(dimension);

        fill();
        inventory.setItem(INFO, item(dimension.icon(), Messages.dimensionName(dimension), Messages.dimensionLore(locked, unlockAt, false), locked));
        inventory.setItem(LOCK, item(locked ? Material.LIME_DYE : Material.RED_DYE,
                Messages.lockToggleName(dimension, locked), Messages.lockToggleLore(locked)));
        inventory.setItem(TIMER, item(Material.CLOCK, Messages.TIMER_NAME, Messages.timerLore(unlockAt, locked)));
        inventory.setItem(CLEAR_TIMER, unlockAt == null
                ? item(Material.GRAY_DYE, Messages.NO_TIMER_NAME, List.of())
                : item(Material.BARRIER, Messages.CLEAR_TIMER_NAME, Messages.CLEAR_TIMER_LORE));
        inventory.setItem(BACK, item(Material.ARROW, Messages.BACK_NAME, List.of()));
    }

    @Override
    public void click(Player player, int slot, ClickType click) {
        DimensionManager dimensions = plugin.dimensions();

        switch (slot) {
            case LOCK -> {
                if (dimensions.isLocked(dimension)) {
                    dimensions.unlock(dimension);
                    player.sendMessage(Messages.unlocked(dimension));
                } else {
                    dimensions.lock(dimension);
                    player.sendMessage(Messages.locked(dimension));
                }
                player.playSound(Messages.SOUND_CLICK);
                render(player);
            }
            case TIMER -> {
                player.playSound(Messages.SOUND_CLICK);
                later(() -> new UnlockTimeMenu(plugin, dimension).open(player));
            }
            case CLEAR_TIMER -> {
                if (dimensions.unlockAt(dimension) == null) return;
                dimensions.clearUnlockTime(dimension);
                player.sendMessage(Messages.timerCleared(dimension));
                player.playSound(Messages.SOUND_CLICK);
                render(player);
            }
            case BACK -> {
                player.playSound(Messages.SOUND_CLICK);
                later(() -> new AdminMenu(plugin).open(player));
            }
            default -> {}
        }
    }
}
