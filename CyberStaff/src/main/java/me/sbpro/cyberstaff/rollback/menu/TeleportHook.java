package me.sbpro.cyberstaff.rollback.menu;

import me.sbpro.cyberteleport.CyberTeleport;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/**
 * Teleports through CyberTeleport (its message and sound, and it cancels any pending /tp countdown).
 * Only loaded when CyberTeleport is enabled, so CyberStaff still runs without it.
 */
final class TeleportHook {

    private TeleportHook() {
    }

    static void teleport(Player player, Location location) {
        CyberTeleport.getInstance().getTeleportManager().instantTeleport(player, location, player);
    }
}
