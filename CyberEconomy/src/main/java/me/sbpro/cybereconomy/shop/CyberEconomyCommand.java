package me.sbpro.cybereconomy.shop;

import java.util.List;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import me.sbpro.cybereconomy.Messages;

public final class CyberEconomyCommand implements CommandExecutor, TabCompleter {

    private final ShopManager shop;

    public CyberEconomyCommand(ShopManager shop) {
        this.shop = shop;
    }

    // /cybereconomy reload
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("cyber.economy.reload")) {
            sender.sendMessage(Messages.NO_PERMISSION);
            return true;
        }
        if (args.length != 1 || !args[0].equalsIgnoreCase("reload")) {
            sender.sendMessage(Messages.SHOP_RELOAD_USAGE);
            return true;
        }

        if (shop.load()) {
            sender.sendMessage(Messages.shopReloaded(shop.sections().size()));
        } else {
            sender.sendMessage(Messages.SHOP_RELOAD_FAILED);
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1 && sender.hasPermission("cyber.economy.reload") && "reload".startsWith(args[0].toLowerCase())) {
            return List.of("reload");
        }
        return List.of();
    }
}
