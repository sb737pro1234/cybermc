package me.sbpro.cybersurvival.commands.enderchest;

import me.sbpro.cybersurvival.Messages;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class EnderChestCommand implements CommandExecutor, TabCompleter {

    private final EnderChestManager manager;

    public EnderChestCommand(EnderChestManager manager) {
        this.manager = manager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        if (!(sender instanceof Player player)) {
            sender.sendMessage(Messages.PLAYER_ONLY);
            return true;
        }

        // /enderchest
        if (args.length == 0) {
            manager.open(player, player, null);
            return true;
        }

        // /enderchest <player>
        if (!player.hasPermission("cyber.enderchest.others")) {
            player.sendMessage(Messages.NO_PERMISSION);
            return true;
        }

        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) {
            player.sendMessage(Messages.ENDERCHEST_PLAYER_OFFLINE);
            return true;
        }

        if (!target.equals(player)) {
            player.sendMessage(Messages.openingEnderChest(target.getName()));
        }

        manager.open(player, target, null);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length != 1 || !sender.hasPermission("cyber.enderchest.others")) {
            return Collections.emptyList();
        }

        String typed = args[0].toLowerCase();
        return Bukkit.getOnlinePlayers().stream()
                .map(Player::getName)
                .filter(name -> name.toLowerCase().startsWith(typed))
                .toList();
    }
}
