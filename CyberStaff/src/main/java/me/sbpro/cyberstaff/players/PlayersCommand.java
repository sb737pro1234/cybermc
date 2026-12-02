package me.sbpro.cyberstaff.players;

import me.sbpro.cyberstaff.CyberStaff;
import me.sbpro.cyberstaff.Messages;
import me.sbpro.cyberstaff.util.PlayerLookup;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** /players [player] (aliases /check, /view): the players menu, or one player's dialog. */
public final class PlayersCommand implements CommandExecutor, TabCompleter {

    private final CyberStaff plugin;
    private final PlayersMenus menus;

    public PlayersCommand(CyberStaff plugin, PlayersMenus menus) {
        this.plugin = plugin;
        this.menus = menus;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player viewer)) {
            sender.sendMessage(Messages.PLAYER_ONLY);
            return true;
        }
        if (!viewer.hasPermission(PlayersMenus.PERMISSION)) {
            viewer.sendMessage(Messages.NO_PERMISSION);
            return true;
        }

        if (args.length == 0) {
            menus.refreshAndOpenList(viewer);
            return true;
        }
        if (args.length != 1) {
            viewer.sendMessage(Messages.playersUsage(label));
            return true;
        }

        openPlayer(plugin, viewer, args[0], menus::openPlayer);
        return true;
    }

    /** Finds a player by name (online, then the network player table), then runs the action. */
    public static void openPlayer(CyberStaff plugin, Player viewer, String name, PlayerAction action) {
        PlayerLookup.find(plugin, name).whenComplete((result, throwable) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (!viewer.isOnline()) {
                return;
            }
            if (throwable != null) {
                viewer.sendMessage(Messages.DATABASE_ERROR);
                return;
            }
            if (!result.found()) {
                viewer.sendMessage(Messages.UNKNOWN_PLAYER);
                return;
            }
            action.open(viewer, result.uuid(), result.name());
        }));
    }

    @FunctionalInterface
    public interface PlayerAction {
        void open(Player viewer, java.util.UUID uuid, String name);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length != 1 || !sender.hasPermission(PlayersMenus.PERMISSION)) {
            return List.of();
        }
        String input = args[0].toLowerCase(Locale.ROOT);
        List<String> names = new ArrayList<>();
        for (Player online : Bukkit.getOnlinePlayers()) {
            if ((!(sender instanceof Player viewer) || viewer.canSee(online))
                    && online.getName().toLowerCase(Locale.ROOT).startsWith(input)) {
                names.add(online.getName());
            }
        }
        names.sort(String.CASE_INSENSITIVE_ORDER);
        return names;
    }
}
