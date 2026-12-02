package me.sbpro.cyberquests.commands;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

import java.util.Locale;

/**
 * Makes /help open the Tutorial. Bukkit's own /help is registered before plugins load, so the "help" alias in
 * plugin.yml alone can lose that conflict; rewriting the command here works either way. The rewritten
 * "/tutorial" also counts for the "Do /tutorial" quest.
 */
public class HelpRedirectListener implements Listener {

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        String message = event.getMessage();
        String label = message.substring(1).trim().split("\\s+", 2)[0].toLowerCase(Locale.ROOT);
        // /help, /help <page>, /bukkit:help, /minecraft:help
        if (label.equals("help") || label.endsWith(":help")) {
            event.setMessage("/tutorial");
        }
    }
}
