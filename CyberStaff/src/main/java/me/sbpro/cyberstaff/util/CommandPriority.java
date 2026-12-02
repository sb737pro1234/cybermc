package me.sbpro.cyberstaff.util;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.ServerLoadEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Makes CyberStaff's commands win over other plugins that use the same names
 * (e.g. FAWE's /inspect). Bukkit gives a bare label to whichever plugin registers it first,
 * so once every plugin has loaded, CyberStaff takes its labels (and aliases) back.
 * The other plugin's command still works with its prefix, e.g. /fastasyncworldedit:inspect.
 */
public final class CommandPriority implements Listener {

    private final JavaPlugin plugin;

    public CommandPriority(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onServerLoad(ServerLoadEvent event) {
        // Now, and again next tick for plugins (like WorldEdit/FAWE) that register their commands late.
        claimLabels();
        Bukkit.getScheduler().runTask(plugin, this::claimLabels);
    }

    public void claimLabels() {
        Map<String, Command> known = Bukkit.getCommandMap().getKnownCommands();
        List<String> taken = new ArrayList<>();

        for (String name : plugin.getDescription().getCommands().keySet()) {
            PluginCommand command = plugin.getCommand(name);
            if (command == null) {
                continue;
            }

            List<String> labels = new ArrayList<>();
            labels.add(command.getName());
            labels.addAll(command.getAliases());

            for (String label : labels) {
                Command current = known.get(label.toLowerCase());
                if (current != command) {
                    known.put(label.toLowerCase(), command);
                    taken.add("/" + label + (current instanceof PluginCommand other
                            ? " (from " + other.getPlugin().getName() + ")"
                            : ""));
                }
            }
        }

        if (!taken.isEmpty()) {
            plugin.getLogger().info("Took back command names: " + String.join(", ", taken));
            Bukkit.getOnlinePlayers().forEach(Player::updateCommands);
        }
    }
}
