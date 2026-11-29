package me.sbpro.cybereconomy.shop.menu;

import java.util.HashMap;
import java.util.Map;

import net.kyori.adventure.text.Component;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import me.sbpro.cybereconomy.Messages;
import me.sbpro.cybereconomy.shop.ShopItem;
import me.sbpro.cybereconomy.shop.ShopManager;
import me.sbpro.cybereconomy.shop.ShopTransactions;
import me.sbpro.cybereconomy.shop.config.ItemMenuLayout;
import me.sbpro.cybereconomy.shop.config.ItemMenuLayout.Button;
import me.sbpro.cybereconomy.shop.config.Text;
import me.sbpro.cybereconomy.shop.economy.ShopEconomy;
import me.sbpro.cybereconomy.util.ConfirmMenu;

/**
 * Opens when a shop item is clicked: sell inventory / stack / 1 on the left, the item and back in the middle,
 * buy 1 / stack / inventory on the right. Buttons are left out when the item can't be sold / bought (price -1).
 * Everything but buying a whole inventory happens straight away.
 */
public final class ItemMenu implements ShopMenu {

    /** Command items have no real stack, "buy stack" buys 64 of them. */
    private static final int COMMAND_STACK = 64;

    private final ShopManager shop;
    private final Player player;
    private final ShopItem item;
    private final Runnable back;
    private final ItemMenuLayout layout;
    private final Inventory inventory;
    private Map<Integer, Button> buttons = new HashMap<>();

    /** {@code back} reopens the section page, null closes the menu instead. */
    public ItemMenu(ShopManager shop, Player player, ShopItem item, Runnable back) {
        this.shop = shop;
        this.player = player;
        this.item = item;
        this.back = back;
        this.layout = shop.itemMenuLayout();

        Component name = item.shopName() != null && !item.shopName().isBlank()
                ? Text.parse(item.shopName())
                : item.template().effectiveName();
        this.inventory = Bukkit.createInventory(this, ItemMenuLayout.ROWS * 9, Messages.shopItemMenuTitle(name));
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    @Override
    public Player viewer() {
        return player;
    }

    @Override
    public void open() {
        render();
        player.openInventory(inventory);
    }

    private void render() {
        inventory.clear();

        ItemStack display = shop.displayItem(player, item);
        display.setAmount(1);
        inventory.setItem(layout.itemSlot(), display);

        ItemStack backItem = shop.menuItem(layout.back(), Map.of(), player, "menus.yml item-menu.back-button");
        if (backItem != null) inventory.setItem(layout.backSlot(), backItem);

        buttons = new HashMap<>();
        ShopEconomy economy = item.section().economy();
        for (Button button : Button.values()) {
            ConfigurationSection spec = layout.button(button);
            if (spec == null || !available(button)) continue;

            int amount = amount(button);
            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("%amount%", String.valueOf(amount));
            placeholders.put("%price%", economy.format(price(button, amount)));

            ItemStack stack = shop.menuItem(spec, placeholders, player, "menus.yml item-menu.buttons." + button.configKey());
            if (stack == null) continue;

            int column = layout.column(button);
            for (int row = 0; row < ItemMenuLayout.ROWS; row++) {
                int slot = row * 9 + column;
                inventory.setItem(slot, stack.clone());
                buttons.put(slot, button);
            }
        }
    }

    /** Buttons that can never work for this item (price -1, or "buy inventory" on command items) are left empty. */
    private boolean available(Button button) {
        if (button.sell()) return item.canSell();
        if (!item.canBuy()) return false;
        return !(item.isCommand() && button == Button.BUY_INVENTORY);
    }

    private int amount(Button button) {
        int stackSize = item.isCommand() ? COMMAND_STACK : Math.max(1, item.template().getMaxStackSize());
        ShopTransactions transactions = shop.transactions();
        return switch (button) {
            case SELL_INVENTORY -> transactions.count(player, item);
            case BUY_INVENTORY -> transactions.space(player, item);
            case SELL_STACK, BUY_STACK -> stackSize;
            case SELL_ONE, BUY_ONE -> 1;
        };
    }

    private double price(Button button, int amount) {
        return button.sell() ? shop.sellTotal(player, item, amount) : shop.buyTotal(player, item, amount);
    }

    @Override
    public void click(InventoryClickEvent event) {
        if (event.getClickedInventory() != inventory) return;

        if (event.getSlot() == layout.backSlot()) {
            player.playSound(Messages.SOUND_CLICK);
            if (back == null) {
                player.closeInventory();
            } else {
                back.run();
            }
            return;
        }

        Button button = buttons.get(event.getSlot());
        if (button == null) return;

        int amount = amount(button);
        if (button.sell()) {
            sellClick(button, amount);
        } else {
            buyClick(button, amount);
        }
        render();
    }

    private void sellClick(Button button, int amount) {
        ShopTransactions transactions = shop.transactions();
        int have = transactions.count(player, item);
        if (have <= 0) {
            shop.error(player, Messages.SHOP_NONE_TO_SELL);
            return;
        }
        if (have < amount) {
            shop.error(player, Messages.shopNotEnoughItems(amount));
            return;
        }

        if (button == Button.SELL_INVENTORY) {
            transactions.sellAll(player, item, "item menu");
        } else {
            transactions.sell(player, item, amount, "item menu");
        }
    }

    private void buyClick(Button button, int amount) {
        if (!item.isCommand()) {
            int space = shop.transactions().space(player, item);
            boolean noSpace = button == Button.BUY_INVENTORY ? space <= 0 : space < amount && !shop.settings().dropRemaining;
            if (noSpace) {
                shop.error(player, Messages.SHOP_MORE_SPACE_NEEDED);
                return;
            }
        }

        ShopEconomy economy = item.section().economy();
        double price = shop.buyTotal(player, item, amount);
        if (economy.balance(player) < price) {
            shop.error(player, Messages.shopNotEnoughMoney(economy.friendlyName()));
            return;
        }

        if (button == Button.BUY_INVENTORY) {
            confirmBuyInventory(amount, price);
        } else {
            shop.transactions().buy(player, item, amount, "item menu");
        }
    }

    private void confirmBuyInventory(int amount, double price) {
        ItemStack display = shop.displayItem(player, item);
        display.setAmount(1);

        ConfirmMenu.open(player,
                Messages.shopBuyInventoryConfirmTitle(),
                display,
                Messages.shopBuyInventoryConfirmLore(amount, item.section().economy().format(price)),
                Messages.shopBuyInventoryCancelLore(),
                () -> {
                    shop.transactions().buy(player, item, amount, "item menu (buy inventory)");
                    new ItemMenu(shop, player, item, back).open();
                },
                () -> new ItemMenu(shop, player, item, back).open());
    }
}
