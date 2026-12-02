package me.sbpro.cyberstaff.util;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.plugin.Plugin;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Esc goes back to the previous menu instead of closing.
 *
 * Two ways a menu gets a "previous":
 *  1. Its holder implements {@link EscBack} (CyberStaff's own menus: usually the same as their Back button).
 *  2. It was opened through {@link #open}, which works for any inventory, even other plugins' ones
 *     opened by a command (e.g. /invsee, /enderchest, /lostitems from a dialog). The first inventory
 *     opened during {@code open} gets that return action.
 *
 * Only a real Esc by the player counts; switching to another menu does not trigger it.
 * (Dialogs don't need this: Esc already runs their Back/exit button.)
 */
public final class MenuReturn implements Listener {

    private record Bound(Inventory inventory, Runnable back) {
    }

    private static Plugin plugin;
    private static final Map<UUID, Runnable> pending = new HashMap<>();
    private static final Map<UUID, Bound> bound = new HashMap<>();

    public MenuReturn(Plugin plugin) {
        MenuReturn.plugin = plugin;
    }

    /**
     * Runs {@code open} (e.g. a command that opens an inventory). If it opens an inventory,
     * pressing Esc in that inventory runs {@code back}.
     */
    public static void open(Player player, Runnable open, Runnable back) {
        UUID uuid = player.getUniqueId();
        pending.put(uuid, back);
        open.run();
        // Nothing opened this tick (e.g. no permission) -> forget it, so it can't fire later.
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (pending.get(uuid) == back) {
                pending.remove(uuid);
            }
        });
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onOpen(InventoryOpenEvent event) {
        Runnable back = pending.remove(event.getPlayer().getUniqueId());
        if (back != null) {
            bound.put(event.getPlayer().getUniqueId(), new Bound(event.getInventory(), back));
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) {
            return;
        }
        boolean esc = event.getReason() == InventoryCloseEvent.Reason.PLAYER;

        Bound target = bound.get(player.getUniqueId());
        if (target != null && target.inventory().equals(event.getInventory())) {
            bound.remove(player.getUniqueId());
            if (esc) {
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (player.isOnline()) {
                        target.back().run();
                    }
                });
            }
            return;
        }

        if (esc && event.getInventory().getHolder(false) instanceof EscBack menu) {
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (player.isOnline()) {
                    menu.onEsc(player);
                }
            });
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        pending.remove(event.getPlayer().getUniqueId());
        bound.remove(event.getPlayer().getUniqueId());
    }
}
