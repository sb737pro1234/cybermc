package me.sbpro.cybersurvival.world;

import me.sbpro.cybersurvival.CyberSurvival;
import me.sbpro.cybersurvival.Messages;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.server.ServerCommandEvent;

/**
 * Lets /gamerule run as normal, then reminds the sender that pvp and keep_inventory
 * are controlled by the CyberSurvival config (and get overwritten on reload/restart).
 */
public final class GameRuleCommandListener implements Listener {

    private final CyberSurvival plugin;

    public GameRuleCommandListener(CyberSurvival plugin) {
        this.plugin = plugin;
    }

    // Players type "/gamerule ..."
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerCommand(PlayerCommandPreprocessEvent event) {
        handle(event.getPlayer(), event.getMessage());
    }

    // Console types "gamerule ..." (no slash)
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onServerCommand(ServerCommandEvent event) {
        handle(event.getSender(), event.getCommand());
    }

    private void handle(CommandSender sender, String input) {
        if (!isGameRuleCommand(input) || !sender.hasPermission("minecraft.command.gamerule")) {
            return;
        }

        // Next tick so it shows after the vanilla gamerule output
        Bukkit.getScheduler().runTask(plugin, () -> sender.sendMessage(Messages.GAMERULE_CONFIG_NOTICE));
    }

    private static boolean isGameRuleCommand(String input) {
        String text = input.trim();
        if (text.startsWith("/")) {
            text = text.substring(1);
        }

        String label = text.split(" ", 2)[0].toLowerCase();
        return label.equals("gamerule") || label.equals("minecraft:gamerule");
    }
}
