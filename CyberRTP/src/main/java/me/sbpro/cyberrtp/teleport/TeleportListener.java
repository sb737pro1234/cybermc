package me.sbpro.cyberrtp.teleport;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerTeleportEvent;

/** Resets fall distance on teleport so players never take fall damage from where they came from. */
public final class TeleportListener implements Listener {

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        event.getPlayer().setFallDistance(0.0F);
    }
}
