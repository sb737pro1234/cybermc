package me.sbpro.cyberevents.commands.event;

import java.util.List;
import java.util.Locale;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import me.sbpro.cyberevents.CyberEvents;
import me.sbpro.cyberevents.Messages;
import me.sbpro.cyberevents.Permissions;

public final class EventCommand implements CommandExecutor, TabCompleter {

    private static final List<String> ADMIN_SUBCOMMANDS = List.of("warzonewand");

    private final CyberEvents plugin;

    public EventCommand(CyberEvents plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(Permissions.ADMIN)) {
            sender.sendMessage(Messages.NO_PERMISSION);
            return true;
        }

        if (args.length < 2 || !args[0].equalsIgnoreCase("admin")) {
            sender.sendMessage(Messages.usage(Messages.USAGE_ADMIN));
            return true;
        }

        switch (args[1].toLowerCase(Locale.ROOT)) {
            // /event admin warzonewand
            case "warzonewand" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(Messages.PLAYER_ONLY);
                    return true;
                }
                plugin.wand().give(player);
                player.sendMessage(Messages.WAND_GIVEN);
            }

            default -> sender.sendMessage(Messages.usage(Messages.USAGE_ADMIN));
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission(Permissions.ADMIN)) return List.of();

        if (args.length == 1) return filter(List.of("admin"), args[0]);
        if (args.length == 2 && args[0].equalsIgnoreCase("admin")) return filter(ADMIN_SUBCOMMANDS, args[1]);
        return List.of();
    }

    private static List<String> filter(List<String> options, String typed) {
        String lower = typed.toLowerCase(Locale.ROOT);
        return options.stream().filter(option -> option.startsWith(lower)).toList();
    }
}
