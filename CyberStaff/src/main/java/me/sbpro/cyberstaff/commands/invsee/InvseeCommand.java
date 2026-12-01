package me.sbpro.cyberstaff.commands.invsee;

import me.sbpro.cyberstaff.Messages;
import me.sbpro.cyberstaff.staffmode.StaffModeManager;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;

/**
 * /invsee <player>
 *
 * Opens a 6-row menu of an online player's armour, off hand, hotbar and inventory (see InvseeHolder).
 * cyber.staff.invsee        -> view only
 * cyber.staff.invsee.modify -> can also move/take items
 */
public final class InvseeCommand implements CommandExecutor, TabCompleter {

    public static final String PERMISSION = "cyber.staff.invsee";
    public static final String PERMISSION_MODIFY = "cyber.staff.invsee.modify";

    private final StaffModeManager staffMode;

    public InvseeCommand(StaffModeManager staffMode) {
        this.staffMode = staffMode;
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

        if (!staffMode.require(viewer)) {
            return true;
        }

        // /invsee <player>
        if (args.length != 1) {
            viewer.sendMessage(Messages.INVSEE_USAGE);
            return true;
        }

        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null || !viewer.canSee(target)) {
            viewer.sendMessage(Messages.PLAYER_NOT_ONLINE);
            return true;
        }

        if (target.equals(viewer)) {
            viewer.sendMessage(Messages.INVSEE_SELF);
            return true;
        }

        boolean canEdit = viewer.hasPermission(PERMISSION_MODIFY);

        viewer.openInventory(new InvseeHolder(target, canEdit).getInventory());
        viewer.sendMessage(Messages.invseeOpened(target.getName(), canEdit));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {

        if (args.length != 1 || !sender.hasPermission(PERMISSION)) {
            return List.of();
        }

        String input = args[0].toLowerCase(Locale.ROOT);

        return Bukkit.getOnlinePlayers().stream()
                .filter(online -> !(sender instanceof Player viewer)
                        || (viewer.canSee(online) && !viewer.equals(online)))
                .map(Player::getName)
                .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(input))
                .sorted()
                .toList();
    }
}
