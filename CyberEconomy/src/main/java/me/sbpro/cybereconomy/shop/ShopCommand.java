package me.sbpro.cybereconomy.shop;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import me.sbpro.cybereconomy.Messages;

public final class ShopCommand implements CommandExecutor, TabCompleter {

    public static final String OTHERS_PERMISSION = "cyber.shop.others";

    private final ShopManager shop;

    public ShopCommand(ShopManager shop) {
        this.shop = shop;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!shop.loaded()) {
            sender.sendMessage(Messages.SHOP_RELOAD_FAILED);
            return true;
        }

        // /shop <section> <player>
        if (args.length >= 2) {
            if (!sender.hasPermission(OTHERS_PERMISSION)) {
                sender.sendMessage(Messages.NO_PERMISSION);
                return true;
            }

            Player target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                sender.sendMessage(Messages.SHOP_PLAYER_NOT_FOUND);
                return true;
            }

            ShopSection section = openable(args[0]);
            if (section == null) {
                sender.sendMessage(Messages.SHOP_SECTION_NOT_FOUND);
                return true;
            }

            boolean disableBack = sender instanceof Player ? shop.settings().disableBackDirect : shop.settings().disableBackConsole;
            shop.openSection(target, section, 0, disableBack ? null : () -> shop.openMain(target));
            if (sender != target) sender.sendMessage(Messages.shopOpenedFor(target.getName(), section.id()));
            return true;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage(Messages.PLAYER_ONLY);
            return true;
        }
        if (!player.hasPermission("cyber.shop")) {
            player.sendMessage(Messages.NO_PERMISSION);
            return true;
        }

        // /shop
        if (args.length == 0) {
            shop.openMain(player);
            return true;
        }

        // /shop <section>
        ShopSection section = openable(args[0]);
        if (section == null) {
            player.sendMessage(Messages.SHOP_SECTION_NOT_FOUND);
            return true;
        }

        shop.openSection(player, section, 0, shop.settings().disableBackDirect ? null : () -> shop.openMain(player));
        return true;
    }

    /** Sub sections and display items can't be opened by command. */
    private ShopSection openable(String id) {
        ShopSection section = shop.section(id);
        if (section == null || section.subSection() || section.displayItem()) return null;
        return section;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> result = new ArrayList<>();

        if (args.length == 1) {
            String typed = args[0].toLowerCase(Locale.ROOT);
            for (ShopSection section : shop.sections()) {
                if (section.subSection() || section.displayItem()) continue;
                if (sender instanceof Player player && !shop.canAccess(player, section)) continue;
                if (section.id().toLowerCase(Locale.ROOT).startsWith(typed)) result.add(section.id());
            }
        } else if (args.length == 2 && sender.hasPermission(OTHERS_PERMISSION)) {
            String typed = args[1].toLowerCase(Locale.ROOT);
            for (Player online : Bukkit.getOnlinePlayers()) {
                if (online.getName().toLowerCase(Locale.ROOT).startsWith(typed)) result.add(online.getName());
            }
        }
        return result;
    }
}
