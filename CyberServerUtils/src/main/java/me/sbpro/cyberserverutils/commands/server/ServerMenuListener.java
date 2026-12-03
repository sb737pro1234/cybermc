package me.sbpro.cyberserverutils.commands.server;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.plugin.Plugin;

import me.sbpro.cyberserverutils.Messages;

/** Clicking a server in the /server menu closes it and sends you there through the proxy. */
public final class ServerMenuListener implements Listener {

    private final Plugin plugin;

    public ServerMenuListener(Plugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder(false) instanceof ServerMenuHolder holder)) return;

        // Nothing in the menu (or your own inventory while it's open) can be moved
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getClickedInventory() != holder.getInventory()) return;

        ServerMenuHolder.Entry entry = holder.entry(event.getSlot());
        if (entry == null) return;

        player.closeInventory();
        if (entry.server() == null) return;

        player.sendMessage(Messages.serverConnecting(entry.displayName()));
        ServerConnector.connect(plugin, player, entry.server());
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder(false) instanceof ServerMenuHolder) {
            event.setCancelled(true);
        }
    }
}
