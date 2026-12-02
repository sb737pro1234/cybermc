package me.sbpro.cyberstaff.anticheat.menu;

import me.sbpro.cyberstaff.CyberStaff;
import me.sbpro.cyberstaff.Messages;
import me.sbpro.cyberstaff.anticheat.FlagManager;
import me.sbpro.cyberstaff.anticheat.FlagSummary;
import me.sbpro.cyberstaff.players.PlayersCommand;
import me.sbpro.cyberstaff.players.PlayersMenus;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** /flags [player] (alias /anticheat): the /players menu, or one player's flags. */
public final class FlagsCommand implements CommandExecutor, TabCompleter {

    private final CyberStaff plugin;
    private final FlagManager flags;
    private final PlayersMenus players;

    public FlagsCommand(CyberStaff plugin, FlagManager flags, PlayersMenus players) {
        this.plugin = plugin;
        this.flags = flags;
        this.players = players;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        if (!(sender instanceof Player viewer)) {
            sender.sendMessage(Messages.PLAYER_ONLY);
            return true;
        }
        if (!viewer.hasPermission(FlagManager.PERMISSION_VIEW)) {
            viewer.sendMessage(Messages.NO_PERMISSION);
            return true;
        }

        if (args.length == 0) {
            players.refreshAndOpenList(viewer);
            return true;
        }
        if (args.length != 1) {
            viewer.sendMessage(Messages.flagsUsage(label));
            return true;
        }

        // Flagged players by name first (works for players who never joined this server)
        for (FlagSummary summary : flags.flaggedPlayers()) {
            if (summary.name().equalsIgnoreCase(args[0])) {
                players.openFlags(viewer, summary.uuid(), summary.name());
                return true;
            }
        }
        PlayersCommand.openPlayer(plugin, viewer, args[0], players::openFlags);
        return true;
    }

    /** Flagged players first, then everyone online. */
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length != 1 || !sender.hasPermission(FlagManager.PERMISSION_VIEW)) {
            return List.of();
        }
        String input = args[0].toLowerCase(Locale.ROOT);
        List<String> names = new ArrayList<>();

        for (FlagSummary summary : flags.flaggedPlayers()) {
            if (summary.name().toLowerCase(Locale.ROOT).startsWith(input)) {
                names.add(summary.name());
            }
        }
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (online.getName().toLowerCase(Locale.ROOT).startsWith(input)
                    && (!(sender instanceof Player viewer) || viewer.canSee(online))
                    && names.stream().noneMatch(online.getName()::equalsIgnoreCase)) {
                names.add(online.getName());
            }
        }
        return names;
    }
}
