package me.sbpro.cyberserverutils.commands.clearlag;

import java.util.List;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import me.sbpro.cyberserverutils.CyberServerUtils;
import me.sbpro.cyberserverutils.Messages;
import me.sbpro.cyberserverutils.clearing.ClearManager;

public final class ClearLagCommand implements CommandExecutor, TabCompleter {

    private static final String ADMIN_PERMISSION = "cyber.clearlag.admin";

    /** /clearlag safemobs and its aliases. */
    private static final List<String> SAFE_MOBS_ALIASES = List.of("safemobs", "safe", "whitelist", "protected");

    private final CyberServerUtils plugin;

    public ClearLagCommand(CyberServerUtils plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        ClearManager clearManager = plugin.clearManager();
        boolean admin = sender.hasPermission(ADMIN_PERMISSION);

        // /clearlag
        if (args.length == 0) {
            int remaining = clearManager.remaining();
            if (remaining < 0) {
                sender.sendMessage(Messages.CLEAR_DISABLED);
            } else {
                sender.sendMessage(Messages.nextClear(remaining));
            }
            return true;
        }

        // /clearlag safemobs (everyone)
        if (args.length == 1 && SAFE_MOBS_ALIASES.contains(args[0].toLowerCase())) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(Messages.PLAYER_ONLY);
                return true;
            }
            SafeMobsMenuHolder menu = SafeMobsMenuHolder.create(clearManager.settings().whitelist());
            if (menu == null) {
                sender.sendMessage(Messages.SAFE_MOBS_NONE);
            } else {
                player.openInventory(menu.getInventory());
            }
            return true;
        }

        if (args.length != 1 || !(args[0].equalsIgnoreCase("now") || args[0].equalsIgnoreCase("status"))) {
            sender.sendMessage(Messages.usageClearLag(label, admin));
            return true;
        }

        if (!admin) {
            sender.sendMessage(Messages.NO_PERMISSION);
            return true;
        }

        if (!clearManager.running()) {
            sender.sendMessage(Messages.CLEAR_DISABLED);
            return true;
        }

        // /clearlag now (jumps the countdown to 10 seconds; the result is sent when it clears)
        if (args[0].equalsIgnoreCase("now")) {
            if (!clearManager.clearSoon(sender)) {
                sender.sendMessage(Messages.clearAlreadySoon(clearManager.remaining()));
            } else if (!(sender instanceof Player)) {
                // Players see the countdown themselves
                sender.sendMessage(Messages.clearStarted(ClearManager.CLEAR_NOW_SECONDS));
            }
            return true;
        }

        // /clearlag status
        sender.sendMessage(Messages.STATUS_HEADER);
        sender.sendMessage(Messages.statusNext(clearManager.remaining()));
        sender.sendMessage(Messages.statusInterval(clearManager.settings().interval()));
        sender.sendMessage(Messages.statusLock(clearManager.settings().dropLock(), clearManager.settings().freeze()));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1) {
            String input = args[0].toLowerCase();
            List<String> options = sender.hasPermission(ADMIN_PERMISSION) ? List.of("now", "status", "safemobs") : List.of("safemobs");
            return options.stream().filter(option -> option.startsWith(input)).toList();
        }
        return List.of();
    }
}
