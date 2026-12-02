package me.sbpro.cyberstaff.report;

import me.sbpro.cyberstaff.CyberStaff;
import me.sbpro.cyberstaff.Messages;
import me.sbpro.cyberstaff.util.PlayerLookup;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;

/**
 * /report <player>  (everyone)  - opens the report hopper
 * /reports          (staff)     - list of reported players and who reported them
 */
public final class ReportCommand implements CommandExecutor, TabCompleter {

    public static final String PERMISSION = "cyber.report";
    public static final String PERMISSION_STAFF = "cyber.staff.reports";

    private final CyberStaff plugin;
    private final ReportMenus menus;

    public ReportCommand(CyberStaff plugin, ReportMenus menus) {
        this.plugin = plugin;
        this.menus = menus;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        if (!(sender instanceof Player player)) {
            sender.sendMessage(Messages.PLAYER_ONLY);
            return true;
        }

        // /reports
        if (command.getName().equalsIgnoreCase("reports")) {
            if (!player.hasPermission(PERMISSION_STAFF)) {
                player.sendMessage(Messages.NO_PERMISSION);
                return true;
            }
            plugin.getPlayersMenus().refreshAndOpenList(player);
            return true;
        }

        // /report <player>
        if (!player.hasPermission(PERMISSION)) {
            player.sendMessage(Messages.NO_PERMISSION);
            return true;
        }

        if (args.length != 1) {
            player.sendMessage(Messages.REPORT_USAGE);
            return true;
        }

        String name = args[0];

        if (name.equalsIgnoreCase(player.getName())) {
            player.sendMessage(Messages.REPORT_SELF);
            return true;
        }

        PlayerLookup.find(plugin, name).whenComplete((result, throwable) ->
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (!player.isOnline()) {
                        return;
                    }
                    if (throwable != null) {
                        plugin.getLogger().warning("Failed to look up " + name + " for /report: " + throwable.getMessage());
                        player.sendMessage(Messages.DATABASE_ERROR);
                        return;
                    }
                    if (!result.found()) {
                        player.sendMessage(Messages.UNKNOWN_PLAYER);
                        return;
                    }
                    if (result.uuid().equals(player.getUniqueId())) {
                        player.sendMessage(Messages.REPORT_SELF);
                        return;
                    }
                    menus.openQuick(player, result.uuid(), result.name());
                }));

        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {

        if (!command.getName().equalsIgnoreCase("report") || args.length != 1) {
            return List.of();
        }

        String input = args[0].toLowerCase(Locale.ROOT);

        // Only players the sender can see, so vanished staff are not suggested.
        return Bukkit.getOnlinePlayers().stream()
                .filter(online -> !(sender instanceof Player viewer)
                        || (viewer.canSee(online) && !viewer.equals(online)))
                .map(Player::getName)
                .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(input))
                .sorted()
                .toList();
    }
}
