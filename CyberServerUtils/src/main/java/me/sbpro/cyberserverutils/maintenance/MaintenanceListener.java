package me.sbpro.cyberserverutils.maintenance;

import java.util.Locale;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerLoginEvent;
import org.bukkit.event.server.ServerCommandEvent;

import me.sbpro.cyberserverutils.CyberServerUtils;
import me.sbpro.cyberserverutils.Messages;

/** Blocks joins during maintenance and points /whitelist users to /maintenance. */
public final class MaintenanceListener implements Listener {

    private final CyberServerUtils plugin;

    public MaintenanceListener(CyberServerUtils plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    @SuppressWarnings("deprecation")
    public void onLogin(PlayerLoginEvent event) {
        if (event.getResult() != PlayerLoginEvent.Result.ALLOWED) {
            return;
        }
        if (!plugin.maintenance().allowed(event.getPlayer().getUniqueId(), event.getPlayer().getName(),
                event.getPlayer().hasPermission(MaintenanceManager.BYPASS_PERMISSION))) {
            event.disallow(PlayerLoginEvent.Result.KICK_WHITELIST, Messages.MAINTENANCE_KICK);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerCommand(PlayerCommandPreprocessEvent event) {
        if (isWhitelistCommand(event.getMessage().substring(1))) {
            remindLater(event.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onConsoleCommand(ServerCommandEvent event) {
        if (isWhitelistCommand(event.getCommand())) {
            remindLater(event.getSender());
        }
    }

    private static boolean isWhitelistCommand(String command) {
        String label = command.split(" ", 2)[0].toLowerCase(Locale.ROOT);
        return label.equals("whitelist") || label.equals("minecraft:whitelist");
    }

    /** Sent the tick after, so it shows below the vanilla command's own output. */
    private void remindLater(CommandSender sender) {
        Bukkit.getScheduler().runTask(plugin, () -> sender.sendMessage(Messages.USE_MAINTENANCE));
    }
}
