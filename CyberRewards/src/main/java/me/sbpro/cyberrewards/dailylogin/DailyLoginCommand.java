package me.sbpro.cyberrewards.dailylogin;

import java.util.List;
import java.util.stream.IntStream;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import me.sbpro.cyberrewards.CyberRewards;
import me.sbpro.cyberrewards.Messages;

public final class DailyLoginCommand implements CommandExecutor, TabCompleter {

    private static final String ADMIN_PERMISSION = "cyber.rewards.admin";

    private final CyberRewards plugin;

    public DailyLoginCommand(CyberRewards plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        // /dailylogin
        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(Messages.PLAYER_ONLY);
                return true;
            }
            if (plugin.rewards().dayCount() == 0) {
                player.sendMessage(Messages.NO_DAYS);
                return true;
            }
            plugin.openDailyLogin(player);
            return true;
        }

        if (!sender.hasPermission(ADMIN_PERMISSION)) {
            sender.sendMessage(Messages.NO_PERMISSION);
            return true;
        }

        switch (args[0].toLowerCase()) {

            // /dailylogin setDay <day>
            case "setday" -> {
                if (args.length != 2) {
                    sender.sendMessage(Messages.USAGE_SET_DAY);
                    return true;
                }

                Integer day = parseDay(sender, args[1]);
                if (day == null) return true;

                plugin.login().setDay(day);
                plugin.refreshMenus();
                sender.sendMessage(Messages.daySet(day));
            }

            // /dailylogin reload
            case "reload" -> {
                plugin.reload();
                sender.sendMessage(Messages.DAILYLOGIN_RELOADED);
            }

            default -> sender.sendMessage(Messages.USAGE_DAILYLOGIN);
        }
        return true;
    }

    /** Parses a day from 1 to the calendar's length, or sends an error and returns null. */
    private Integer parseDay(CommandSender sender, String raw) {
        int days = plugin.rewards().dayCount();
        if (days == 0) {
            sender.sendMessage(Messages.NO_DAYS);
            return null;
        }

        try {
            int day = Integer.parseInt(raw);
            if (day >= 1 && day <= days) return day;
        } catch (NumberFormatException ignored) {
        }

        sender.sendMessage(Messages.invalidDay(days));
        return null;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission(ADMIN_PERMISSION)) return List.of();

        if (args.length == 1) {
            return filter(List.of("setDay", "reload"), args[0]);
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("setDay")) {
            List<String> days = IntStream.rangeClosed(1, plugin.rewards().dayCount()).mapToObj(String::valueOf).toList();
            return filter(days, args[1]);
        }

        return List.of();
    }

    private static List<String> filter(List<String> options, String input) {
        return options.stream()
                .filter(option -> option.toLowerCase().startsWith(input.toLowerCase()))
                .toList();
    }
}
