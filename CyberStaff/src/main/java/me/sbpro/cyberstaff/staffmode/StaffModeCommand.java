package me.sbpro.cyberstaff.staffmode;

import me.sbpro.cyberstaff.Messages;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;

/** /staffmode (/sfmode, /mod, /moderate): toggles staff mode. */
public final class StaffModeCommand implements CommandExecutor, TabCompleter {

    private final StaffModeManager staffMode;

    public StaffModeCommand(StaffModeManager staffMode) {
        this.staffMode = staffMode;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        if (!(sender instanceof Player player)) {
            sender.sendMessage(Messages.PLAYER_ONLY);
            return true;
        }

        if (!player.hasPermission(StaffModeManager.PERMISSION)) {
            player.sendMessage(Messages.NO_PERMISSION);
            return true;
        }

        staffMode.toggle(player);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return List.of();
    }
}
