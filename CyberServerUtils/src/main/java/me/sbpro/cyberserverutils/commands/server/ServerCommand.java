package me.sbpro.cyberserverutils.commands.server;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import me.sbpro.cyberserverutils.Messages;

/** /server: opens the server menu. */
public final class ServerCommand implements CommandExecutor {

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Messages.PLAYER_ONLY);
            return true;
        }

        player.openInventory(new ServerMenuHolder().getInventory());
        return true;
    }
}
