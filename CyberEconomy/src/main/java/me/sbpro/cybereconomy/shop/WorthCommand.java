package me.sbpro.cybereconomy.shop;

import java.util.List;
import java.util.Locale;

import net.kyori.adventure.text.Component;

import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import me.sbpro.cybereconomy.Messages;
import me.sbpro.cybereconomy.shop.config.ConfigItems;

public final class WorthCommand implements CommandExecutor, TabCompleter {

    private final ShopManager shop;

    public WorthCommand(ShopManager shop) {
        this.shop = shop;
    }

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
        if (!player.hasPermission("cyber.worth")) {
            player.sendMessage(Messages.NO_PERMISSION);
            return true;
        }

        ItemStack stack;
        int stackAmount;
        Component name;

        if (args.length == 0) {
            // /worth (the item in your hand)
            stack = player.getInventory().getItemInMainHand();
            if (stack.isEmpty()) {
                player.sendMessage(Messages.WORTH_USAGE);
                return true;
            }
            stackAmount = stack.getAmount();
            name = stack.effectiveName();
        } else {
            // /worth <item>
            Material material = ConfigItems.material(String.join("_", args));
            if (material == null || !material.isItem() || material.isAir()) {
                player.sendMessage(Messages.worthUnknownItem(String.join(" ", args)));
                return true;
            }
            stack = new ItemStack(material);
            stackAmount = Math.max(1, stack.getMaxStackSize());
            name = Component.translatable(material.translationKey());
        }

        ShopItem sellItem = shop.findSellable(player, stack);
        ShopItem buyItem = shop.findBuyable(player, stack);
        if (sellItem == null && buyItem == null) {
            player.sendMessage(Messages.worthNotInShop(name));
            return true;
        }

        String sellEach = null;
        String sellStack = null;
        if (sellItem != null) {
            var economy = sellItem.section().economy();
            sellEach = economy.format(shop.rawSellTotal(player, sellItem, 1));
            sellStack = economy.format(shop.sellTotal(player, sellItem, stackAmount));
        }

        String buyEach = null;
        if (buyItem != null) {
            var economy = buyItem.section().economy();
            buyEach = economy.format(buyItem.unitBuy() * (1 - shop.discount(player, buyItem.section()) / 100D));
        }

        player.sendMessage(Messages.worth(name, buyEach, sellEach, stackAmount, sellStack));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length != 1 || !shop.loaded()) return List.of();

        String typed = args[0].toLowerCase(Locale.ROOT);
        return shop.shopMaterials().stream()
                .map(material -> material.name().toLowerCase(Locale.ROOT))
                .filter(name -> name.startsWith(typed))
                .sorted()
                .limit(50)
                .toList();
    }
}
