package me.sbpro.cyberserverutils.maintenance;

import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import com.destroystokyo.paper.profile.PlayerProfile;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import me.sbpro.cyberserverutils.CyberServerUtils;
import me.sbpro.cyberserverutils.Messages;

public final class MaintenanceCommand implements CommandExecutor, TabCompleter {

    private final CyberServerUtils plugin;

    public MaintenanceCommand(CyberServerUtils plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        MaintenanceManager maintenance = plugin.maintenance();

        // /maintenance
        if (args.length == 0) {
            sender.sendMessage(Messages.maintenanceStatus(maintenance.enabled(), maintenance.players().size()));
            sender.sendMessage(Messages.usageMaintenance(label));
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);

        // /maintenance on|off
        if (args.length == 1 && (sub.equals("on") || sub.equals("off"))) {
            boolean enable = sub.equals("on");
            if (maintenance.enabled() == enable) {
                sender.sendMessage(Messages.maintenanceAlready(enable));
                return true;
            }
            int kicked = maintenance.setEnabled(enable);
            sender.sendMessage(Messages.maintenanceToggled(enable, kicked));
            return true;
        }

        // /maintenance list
        if (args.length == 1 && sub.equals("list")) {
            sender.sendMessage(Messages.maintenanceList(maintenance.players().values()));
            return true;
        }

        // /maintenance add <player>
        if (args.length == 2 && sub.equals("add")) {
            String name = args[1];
            OfflinePlayer cached = Bukkit.getOfflinePlayerIfCached(name);
            if (cached != null && cached.getName() != null) {
                sender.sendMessage(Messages.maintenanceAdded(cached.getName(), maintenance.add(cached.getUniqueId(), cached.getName())));
                return true;
            }

            // Never joined: look the name up without blocking the server
            PlayerProfile profile = Bukkit.createProfile(name);
            profile.update().whenComplete((updated, error) -> Bukkit.getScheduler().runTask(plugin, () -> {
                if (error != null || updated.getId() == null || updated.getName() == null) {
                    sender.sendMessage(Messages.maintenanceUnknownPlayer(name));
                    return;
                }
                sender.sendMessage(Messages.maintenanceAdded(updated.getName(), maintenance.add(updated.getId(), updated.getName())));
            }));
            return true;
        }

        // /maintenance remove <player>
        if (args.length == 2 && sub.equals("remove")) {
            String removed = maintenance.remove(args[1]);
            sender.sendMessage(removed == null ? Messages.maintenanceNotAdded(args[1]) : Messages.maintenanceRemoved(removed));
            return true;
        }

        sender.sendMessage(Messages.usageMaintenance(label));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1) {
            return filter(Stream.of("on", "off", "add", "remove", "list"), args[0]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("add")) {
            return filter(Bukkit.getOnlinePlayers().stream().map(Player::getName), args[1]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("remove")) {
            return filter(plugin.maintenance().players().values().stream(), args[1]);
        }
        return List.of();
    }

    private static List<String> filter(Stream<String> options, String input) {
        String lower = input.toLowerCase(Locale.ROOT);
        return options.filter(option -> option.toLowerCase(Locale.ROOT).startsWith(lower)).toList();
    }
}
