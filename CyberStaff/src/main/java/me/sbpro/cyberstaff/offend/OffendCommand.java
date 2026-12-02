package me.sbpro.cyberstaff.offend;

import me.sbpro.cyberstaff.CyberStaff;
import me.sbpro.cyberstaff.Messages;
import me.sbpro.cyberstaff.offend.menu.OffendMenus;
import me.sbpro.cyberstaff.reason.PunishmentReason;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.*;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.stream.Collectors;

/**
 * /offend                       -> menu: pick a player, a reason, confirm
 * /offend <player>              -> menu: pick a reason, confirm
 * /offend <player> <reason...>  -> punishes straight away (as before)
 */
public final class OffendCommand implements CommandExecutor, TabCompleter {

    private final CyberStaff plugin;
    private final OffendMenus menus;

    public OffendCommand(CyberStaff plugin, OffendMenus menus) {
        this.plugin = plugin;
        this.menus = menus;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        if (!sender.hasPermission("cyber.staff")) {
            sender.sendMessage(Messages.NO_PERMISSION);
            return true;
        }

        if (!plugin.getStaffModeManager().require(sender)) {
            return true;
        }

        // Menus
        if (args.length < 2) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(Messages.OFFEND_USAGE);
                return true;
            }
            if (args.length == 0) {
                menus.openPlayers(player, 0);
            } else {
                menus.openForName(player, args[0]);
            }
            return true;
        }

        // Full command
        String playerName = args[0];
        String[] reasonWords = Arrays.copyOfRange(args, 1, args.length);

        PunishmentReason reason = plugin.getReasonManager().resolve(reasonWords).orElse(null);
        if (reason == null) {
            sender.sendMessage(Messages.reasonError(plugin.getReasonManager(), reasonWords));
            return true;
        }

        OfflinePlayer target = Bukkit.getOfflinePlayer(playerName);

        // Only players who are online or have joined before.
        if (!target.hasPlayedBefore() && !target.isOnline()) {
            sender.sendMessage(Messages.UNKNOWN_PLAYER);
            return true;
        }

        String latestName = target.getName() != null ? target.getName() : playerName;
        PunishmentIssuer.issue(plugin, sender, target.getUniqueId(), latestName, reason);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {

        if (!sender.hasPermission("cyber.staff")) {
            return Collections.emptyList();
        }

        if (args.length == 1) {
            String input = args[0].toLowerCase(Locale.ROOT);
            return Bukkit.getOnlinePlayers().stream()
                    .filter(online -> !(sender instanceof Player viewer) || viewer.canSee(online))
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(input))
                    .sorted()
                    .collect(Collectors.toList());
        }

        return plugin.getReasonManager().complete(Arrays.copyOfRange(args, 1, args.length));
    }
}
