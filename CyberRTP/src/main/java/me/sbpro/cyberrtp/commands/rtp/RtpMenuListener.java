package me.sbpro.cyberrtp.commands.rtp;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

import me.sbpro.cyberrtp.CyberRTP;
import me.sbpro.cyberrtp.config.RtpDimension;

public class RtpMenuListener implements Listener {

    private final CyberRTP plugin;

    public RtpMenuListener(CyberRTP plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder(false) instanceof RtpMenuHolder)) {
            return;
        }
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        RtpDimension dimension = RtpDimension.fromRtpSlot(event.getRawSlot());
        if (dimension != null) {
            player.closeInventory();
            plugin.tracker().start(player, dimension);
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder(false) instanceof RtpMenuHolder) {
            event.setCancelled(true);
        }
    }
}
