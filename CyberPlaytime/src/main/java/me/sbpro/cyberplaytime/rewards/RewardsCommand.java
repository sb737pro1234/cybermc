package me.sbpro.cyberplaytime.rewards;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import me.sbpro.cyberplaytime.CyberPlaytime;
import me.sbpro.cyberplaytime.Messages;
import me.sbpro.cyberplaytime.Rewards;

/** /playtimerewards (also reached through /playtime rewards). */
public final class RewardsCommand implements CommandExecutor, TabCompleter {

    public static final String PERMISSION = "cyber.playtime.rewards";
    public static final String ADMIN_PERMISSION = "cyber.playtime.admin";

    private final CyberPlaytime plugin;

    public RewardsCommand(CyberPlaytime plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        // /playtime rewards
        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(Messages.PLAYER_ONLY);
                return true;
            }
            if (!player.hasPermission(PERMISSION)) {
                player.sendMessage(Messages.NO_PERMISSION);
                return true;
            }

            plugin.openRewards(player);
            return true;
        }

        // /playtime rewards reset <player> [milestone]
        if (args[0].equalsIgnoreCase("reset")) {
            if (!sender.hasPermission(ADMIN_PERMISSION)) {
                sender.sendMessage(Messages.NO_PERMISSION);
                return true;
            }
            if (args.length < 2) {
                sender.sendMessage(Messages.USAGE_REWARDS);
                return true;
            }

            OfflinePlayer target = Bukkit.getPlayerExact(args[1]);
            if (target == null) target = Bukkit.getOfflinePlayerIfCached(args[1]);
            if (target == null || (!target.isOnline() && !target.hasPlayedBefore())) {
                sender.sendMessage(Messages.PLAYER_NOT_FOUND);
                return true;
            }

            Milestone milestone = null;
            if (args.length >= 3) {
                milestone = Rewards.byId(args[2]);
                if (milestone == null) {
                    sender.sendMessage(Messages.INVALID_MILESTONE);
                    return true;
                }
            }

            plugin.claims().reset(target.getUniqueId(), milestone);
            plugin.notifier().forget(target.getUniqueId());

            String name = target.getName() != null ? target.getName() : args[1];
            sender.sendMessage(Messages.rewardsReset(name, milestone));
            return true;
        }

        sender.sendMessage(Messages.USAGE_REWARDS);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(ADMIN_PERMISSION)) return List.of();
        return complete(args);
    }

    /** Suggestions for the arguments after "rewards" (shared with /playtime rewards). */
    static List<String> complete(String[] args) {
        List<String> options = new ArrayList<>();

        if (args.length == 1) {
            options.add("reset");
        } else if (args.length == 2 && args[0].equalsIgnoreCase("reset")) {
            Bukkit.getOnlinePlayers().forEach(player -> options.add(player.getName()));
        } else if (args.length == 3 && args[0].equalsIgnoreCase("reset")) {
            Rewards.MILESTONES.forEach(milestone -> options.add(milestone.id()));
        }

        String prefix = args[args.length - 1].toLowerCase(Locale.ROOT);
        return options.stream().filter(option -> option.toLowerCase(Locale.ROOT).startsWith(prefix)).toList();
    }

    /** Tab completion for /playtime rewards ..., where args still includes "rewards". */
    public static List<String> completeFromPlaytime(CommandSender sender, String[] args) {
        if (!sender.hasPermission(ADMIN_PERMISSION)) return List.of();
        String[] rest = new String[args.length - 1];
        System.arraycopy(args, 1, rest, 0, rest.length);
        return complete(rest);
    }
}
