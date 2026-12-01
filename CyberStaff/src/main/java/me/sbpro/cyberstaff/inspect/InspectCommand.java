package me.sbpro.cyberstaff.inspect;

import me.sbpro.cyberstaff.Messages;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;

/** /inspect <player> (aliases /lookup, /view): staff actions for one player in a dialog. Works on offline players too. */
public final class InspectCommand implements CommandExecutor, TabCompleter {

    public static final String PERMISSION = "cyber.staff.inspect";

    private final InspectMenus menus;

    public InspectCommand(InspectMenus menus) {
        this.menus = menus;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        if (!(sender instanceof Player viewer)) {
            sender.sendMessage(Messages.PLAYER_ONLY);
            return true;
        }

        if (!viewer.hasPermission(PERMISSION)) {
            viewer.sendMessage(Messages.NO_PERMISSION);
            return true;
        }

        if (args.length != 1) {
            viewer.sendMessage(Messages.inspectUsage(label));
            return true;
        }

        Player online = Bukkit.getPlayerExact(args[0]);
        if (online != null && viewer.canSee(online)) {
            menus.open(viewer, online.getUniqueId(), online.getName());
            return true;
        }

        OfflinePlayer offline = Bukkit.getOfflinePlayerIfCached(args[0]);
        if (offline == null || !offline.hasPlayedBefore()) {
            viewer.sendMessage(Messages.INSPECT_UNKNOWN_PLAYER);
            return true;
        }

        menus.open(viewer, offline.getUniqueId(), offline.getName() != null ? offline.getName() : args[0]);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {

        if (args.length != 1 || !sender.hasPermission(PERMISSION)) {
            return List.of();
        }

        String input = args[0].toLowerCase(Locale.ROOT);

        return Bukkit.getOnlinePlayers().stream()
                .filter(online -> !(sender instanceof Player viewer) || viewer.canSee(online))
                .map(Player::getName)
                .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(input))
                .sorted()
                .toList();
    }
}
