package me.sbpro.cyberstaff.players;

import me.sbpro.cyberstaff.CyberStaff;
import me.sbpro.cyberstaff.Messages;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;

/** /inspect <player> (alias /lookup): opens that player's manage menu, same as /players <player>. */
public final class InspectCommand implements CommandExecutor, TabCompleter {

    private final CyberStaff plugin;
    private final PlayersMenus menus;
    private final PlayersCommand players;

    public InspectCommand(CyberStaff plugin, PlayersMenus menus, PlayersCommand players) {
        this.plugin = plugin;
        this.menus = menus;
        this.players = players;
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
        if (args.length != 1) {
            viewer.sendMessage(Messages.inspectUsage(label));
            return true;
        }

        PlayersCommand.openPlayer(plugin, viewer, args[0], menus::openPlayer);
        return true;
    }

    /** Same online player names as /players. */
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return players.onTabComplete(sender, command, alias, args);
    }
}
