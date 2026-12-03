package me.sbpro.cybereconomy.shop;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

import net.kyori.adventure.text.Component;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import me.sbpro.cybereconomy.Messages;
import me.sbpro.cybereconomy.shop.config.ShopSettings;
import me.sbpro.cybereconomy.shop.economy.ShopEconomy;
import me.sbpro.cybereconomy.util.MenuItems;

/** Buying and selling shop items. */
public final class ShopTransactions {

    /** Main inventory slots (hotbar + storage, no armour or offhand). */
    private static final int STORAGE_SLOTS = 36;

    private final ShopManager shop;

    ShopTransactions(ShopManager shop) {
        this.shop = shop;
    }

    // =============================================================
    // Buying
    // =============================================================

    /** Buys {@code amount} items (or runs a command item {@code amount} times). */
    public void buy(Player player, ShopItem item, int amount, String method) {
        if (shop.checkBanned(player) || amount <= 0) return;
        if (!item.canBuy()) {
            shop.error(player, Messages.SHOP_CANNOT_BUY);
            return;
        }

        ShopSettings settings = shop.settings();
        ShopEconomy economy = item.section().economy();

        int giving = amount;
        boolean dropping = false;
        if (!item.isCommand()) {
            int space = space(player.getInventory(), item.template());
            if (space < amount) {
                if (settings.dropRemaining) {
                    dropping = true;
                } else if (space <= 0) {
                    shop.error(player, Messages.SHOP_MORE_SPACE_NEEDED);
                    return;
                } else {
                    giving = space;
                }
            }
        }

        double price = shop.buyTotal(player, item, giving);
        if (!economy.withdraw(player, price)) {
            shop.error(player, Messages.shopNotEnoughMoney(economy.friendlyName()));
            return;
        }

        if (item.isCommand()) {
            runCommands(player, item, giving);
        } else {
            give(player, item.template(), giving, dropping);
        }

        if (giving < amount) player.sendMessage(Messages.shopCouldNotStore(amount - giving));
        if (dropping) player.sendMessage(Messages.SHOP_DROPPING_REMAINING);

        String formatted = economy.format(price);
        notify(player, Messages.shopBought(giving, shop.itemName(item), formatted),
                Messages.shopBoughtActionBar(economy.plain(price)), Messages.SOUND_SHOP_BUY);
        shop.log(player.getName() + " bought " + giving + "x " + shop.plainName(item.template())
                + " for " + formatted + " with the " + method + ".");
    }

    private void runCommands(Player player, ShopItem item, int times) {
        for (int i = 0; i < times; i++) {
            for (String command : item.commands()) {
                String line = command.replace("%player_name%", player.getName())
                        .replace("%player%", player.getName())
                        .replace("%player_uuid%", player.getUniqueId().toString());
                if (line.startsWith("/")) line = line.substring(1);
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), line);
            }
        }
    }

    /** How many of this shop item still fit in the player's main inventory. */
    public int space(Player player, ShopItem item) {
        return space(player.getInventory(), item.template());
    }

    private static int space(PlayerInventory inventory, ItemStack template) {
        int max = template.getMaxStackSize();
        int space = 0;
        for (int slot = 0; slot < STORAGE_SLOTS; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack == null || stack.isEmpty()) {
                space += max;
            } else if (stack.isSimilar(template)) {
                space += Math.max(0, max - stack.getAmount());
            }
        }
        return space;
    }

    private static void give(Player player, ItemStack template, int amount, boolean dropLeftovers) {
        int max = Math.max(1, template.getMaxStackSize());
        while (amount > 0) {
            ItemStack stack = template.clone();
            stack.setAmount(Math.min(max, amount));
            amount -= stack.getAmount();

            Map<Integer, ItemStack> leftovers = player.getInventory().addItem(stack);
            if (dropLeftovers) {
                leftovers.values().forEach(left -> player.getWorld().dropItemNaturally(player.getLocation(), left));
            }
        }
    }

    // =============================================================
    // Selling
    // =============================================================

    /** How many of this shop item the player has. */
    public int count(Player player, ShopItem item) {
        int count = 0;
        for (int slot = 0; slot < STORAGE_SLOTS; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (shop.matches(item, stack)) count += stack.getAmount();
        }
        return count;
    }

    /** Sells every matching item in the player's inventory. */
    public void sellAll(Player player, ShopItem item, String method) {
        sell(player, item, Integer.MAX_VALUE, method);
    }

    /** Sells up to {@code amount} of the item from the player's inventory. */
    public void sell(Player player, ShopItem item, int amount, String method) {
        if (shop.checkBanned(player) || amount <= 0) return;
        if (!item.canSell()) {
            shop.error(player, Messages.SHOP_CANNOT_SELL);
            return;
        }

        int removed = remove(player, item, amount);
        if (removed <= 0) {
            shop.error(player, Messages.SHOP_NONE_TO_SELL);
            return;
        }

        ShopEconomy economy = item.section().economy();
        double price = shop.sellTotal(player, item, removed);
        economy.deposit(player, price);

        String formatted = economy.format(price);
        String plain = economy.plain(price);
        notify(player, Messages.shopSold(plain), Messages.shopSoldActionBar(plain), Messages.SOUND_SHOP_BUY);
        shop.log(player.getName() + " sold " + removed + "x " + shop.plainName(item.template())
                + " for " + formatted + " with the " + method + ".");
    }

    private int remove(Player player, ShopItem item, int max) {
        int removed = 0;
        PlayerInventory inventory = player.getInventory();
        for (int slot = 0; slot < STORAGE_SLOTS && removed < max; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!shop.matches(item, stack)) continue;

            int take = Math.min(stack.getAmount(), max - removed);
            removed += take;
            if (take >= stack.getAmount()) {
                inventory.setItem(slot, null);
            } else {
                stack.setAmount(stack.getAmount() - take);
                inventory.setItem(slot, stack);
            }
        }
        return removed;
    }

    /** What a pile of items would sell for: totals per economy (before rounding) and how many items sell. */
    public record SellPreview(Map<ShopEconomy, Double> totals, int amount) {}

    public SellPreview preview(Player player, List<ItemStack> items) {
        Map<ShopEconomy, Double> totals = new LinkedHashMap<>();
        int amount = 0;
        for (ItemStack stack : items) {
            if (ShulkerItems.hasContents(stack)) {
                for (Inside inside : sellableInside(player, stack)) {
                    totals.merge(inside.item().section().economy(),
                            shop.rawSellTotal(player, inside.item(), inside.amount()), Double::sum);
                    amount += inside.amount();
                }
                continue;
            }

            ShopItem item = shop.findSellable(player, stack);
            if (item == null) continue;

            totals.merge(item.section().economy(), shop.rawSellTotal(player, item, stack.getAmount()), Double::sum);
            amount += stack.getAmount();
        }
        return new SellPreview(totals, amount);
    }

    /** A sellable item inside a shulker box: its slot in the box, what it sells as and how many (times the box stack). */
    private record Inside(int slot, ShopItem item, int amount) {}

    private List<Inside> sellableInside(Player player, ItemStack shulker) {
        List<Inside> found = new ArrayList<>();
        ItemStack[] contents = ShulkerItems.contents(shulker);
        for (int slot = 0; slot < contents.length; slot++) {
            ItemStack stack = contents[slot];
            ShopItem item = shop.findSellable(player, stack);
            if (item != null) found.add(new Inside(slot, item, stack.getAmount() * shulker.getAmount()));
        }
        return found;
    }

    /** "$1200" or "$1200 + 30 Coins" (no thousands separators, the default economy's 0 when nothing sells). */
    public String formatTotals(Map<ShopEconomy, Double> totals) {
        if (totals.isEmpty()) return shop.defaultEconomy().formatUngrouped(0);

        StringJoiner prices = new StringJoiner(" + ");
        totals.forEach((economy, total) -> prices.add(economy.formatUngrouped(economy.round(total, false))));
        return prices.toString();
    }

    /**
     * Sells everything it can from the /sell menu. Totals are added up per economy before rounding.
     * Shulker boxes with items inside have their sellable contents sold (the rest stays in its slot) and are kept;
     * empty ones sell like any other item.
     * With {@code giveBack} the unsold items go back to the player and an empty list is returned. Otherwise the
     * returned list lines up with {@code items}: what's left of each stack, or null where it was sold.
     */
    public List<ItemStack> sellMenu(Player player, List<ItemStack> items, boolean giveBack) {
        if (items.isEmpty()) return List.of();

        boolean banned = shop.settings().bannedGameModes.contains(player.getGameMode());
        Map<ShopEconomy, Double> totals = new LinkedHashMap<>();
        List<ItemStack> left = new ArrayList<>();
        StringJoiner soldNames = new StringJoiner(", ");
        int soldAmount = 0;

        for (ItemStack stack : items) {
            if (banned) {
                left.add(stack);
                continue;
            }

            if (ShulkerItems.hasContents(stack)) {
                List<Inside> inside = sellableInside(player, stack);
                if (!inside.isEmpty()) {
                    ItemStack[] contents = ShulkerItems.contents(stack);
                    for (Inside sold : inside) {
                        contents[sold.slot()] = null;
                        totals.merge(sold.item().section().economy(),
                                shop.rawSellTotal(player, sold.item(), sold.amount()), Double::sum);
                        soldAmount += sold.amount();
                        soldNames.add(sold.amount() + "x " + shop.plainName(sold.item().template()) + " (from a shulker box)");
                    }
                    ShulkerItems.setContents(stack, contents);
                }
                left.add(stack);
                continue;
            }

            ShopItem item = shop.findSellable(player, stack);
            if (item == null) {
                left.add(stack);
                continue;
            }

            totals.merge(item.section().economy(), shop.rawSellTotal(player, item, stack.getAmount()), Double::sum);
            soldAmount += stack.getAmount();
            soldNames.add(stack.getAmount() + "x " + shop.plainName(item.template()));
            left.add(null);
        }

        List<ItemStack> unsold = left;
        if (giveBack) {
            ItemStack[] back = left.stream().filter(stack -> stack != null).toArray(ItemStack[]::new);
            if (back.length > 0) MenuItems.giveOrDrop(player, back);
            unsold = List.of();
        }

        if (banned) {
            shop.checkBanned(player);
            return unsold;
        }
        if (soldAmount == 0) {
            shop.error(player, Messages.SELL_NOTHING_SOLD);
            return unsold;
        }

        StringJoiner prices = new StringJoiner(" + ");
        StringJoiner plainPrices = new StringJoiner(" + ");
        for (Map.Entry<ShopEconomy, Double> entry : totals.entrySet()) {
            ShopEconomy economy = entry.getKey();
            double total = economy.round(entry.getValue(), false);
            economy.deposit(player, total);
            prices.add(economy.format(total));
            plainPrices.add(economy.plain(total));
        }
        String plain = plainPrices.toString();
        notify(player, Messages.shopSold(plain), Messages.shopSoldActionBar(plain), Messages.SOUND_SHOP_BUY);
        shop.log(player.getName() + " sold " + soldNames + " for " + prices + " with the sell menu.");
        return unsold;
    }

    /** Chat message and/or action bar (transaction-messages), plus the sound. */
    private void notify(Player player, Component chat, Component actionBar, net.kyori.adventure.sound.Sound sound) {
        ShopSettings.MessageMode mode = shop.settings().messageMode;
        if (mode != ShopSettings.MessageMode.ACTION_BAR) player.sendMessage(chat);
        if (mode != ShopSettings.MessageMode.CHAT) player.sendActionBar(actionBar);
        player.playSound(sound);
    }
}
