package me.sbpro.cybereconomy.shop;

import java.util.List;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import me.sbpro.cybereconomy.Messages;
import me.sbpro.cybereconomy.shop.menu.SellMenu;

public final class SellCommand implements CommandExecutor, TabCompleter {

    private final ShopManager shop;

    public SellCommand(ShopManager shop) {
        this.shop = shop;
    }

    // /sell
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!shop.loaded()) {
            sender.sendMessage(Messages.SHOP_RELOAD_FAILED);
            return true;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage(Messages.PLAYER_ONLY);
            return true;
        }
        if (!player.hasPermission("cyber.sell")) {
            player.sendMessage(Messages.NO_PERMISSION);
            return true;
        }
        if (shop.checkBanned(player)) return true;

        new SellMenu(shop, player).open();
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return List.of();
    }
}
