package me.sbpro.cybereconomy.shop.menu;

import java.util.HashMap;
import java.util.Map;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import me.sbpro.cybereconomy.Messages;
import me.sbpro.cybereconomy.shop.ShopItem;
import me.sbpro.cybereconomy.shop.ShopManager;
import me.sbpro.cybereconomy.shop.ShopPage;
import me.sbpro.cybereconomy.shop.ShopSection;

/** One page of a shop section. */
public final class SectionMenu implements ShopMenu {

    private final ShopManager shop;
    private final Player player;
    private final ShopSection section;
    private final int page;
    private final Runnable back;
    private final Inventory inventory;
    private Map<Integer, String> navActions = new HashMap<>();

    /** {@code back} runs on the BACK button, null closes the menu instead. */
    public SectionMenu(ShopManager shop, Player player, ShopSection section, int page, Runnable back) {
        this.shop = shop;
        this.player = player;
        this.section = section;
        this.page = page;
        this.back = back;

        ShopPage shopPage = section.pages().get(page);
        this.inventory = Bukkit.createInventory(this, shopPage.rows() * 9, shop.sectionTitle(section, shopPage));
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
        ShopPage shopPage = section.pages().get(page);

        ItemStack fill = shop.menuItem(section.fillItem(), Map.of(), player, "sections/" + section.id() + ".fill-item");
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            inventory.setItem(slot, fill == null ? null : fill.clone());
        }

        shopPage.bySlot().forEach((slot, item) -> inventory.setItem(slot, shop.displayItem(player, item)));

        int pages = section.pages().size();
        navActions = section.navBar().render(inventory, player, page, pages,
                shop.placeholders(player, section.economy(), page, pages), fill, shop.logger());
    }

    /** Reopens this exact page (used by the buy/sell screens' back button). */
    private void reopen() {
        new SectionMenu(shop, player, section, page, back).open();
    }

    @Override
    public void click(InventoryClickEvent event) {
        if (event.getClickedInventory() != inventory) return;

        String action = navActions.get(event.getSlot());
        if (action != null) {
            navClick(action);
            return;
        }

        ShopItem item = section.pages().get(page).bySlot().get(event.getSlot());
        if (item == null) return;

        if (item.isLink()) {
            ShopSection target = shop.section(item.linkedSection());
            if (target == null) return;
            player.playSound(Messages.SOUND_CLICK);
            shop.openSection(player, target, 0, this::reopen);
            return;
        }

        // Any click opens the item's sell/buy menu (items with neither price do nothing)
        if (!item.canBuy() && !item.canSell()) {
            player.playSound(Messages.SOUND_SHOP_ERROR);
            return;
        }
        player.playSound(Messages.SOUND_CLICK);
        shop.openItemMenu(player, item, this::reopen);
    }

    private void navClick(String action) {
        switch (action) {
            case "PAGE_BACK" -> {
                if (page <= 0) return;
                player.playSound(Messages.SOUND_CLICK);
                new SectionMenu(shop, player, section, page - 1, back).open();
            }
            case "PAGE_NEXT" -> {
                if (page >= section.pages().size() - 1) return;
                player.playSound(Messages.SOUND_CLICK);
                new SectionMenu(shop, player, section, page + 1, back).open();
            }
            case "BACK" -> {
                player.playSound(Messages.SOUND_CLICK);
                if (back == null) {
                    player.closeInventory();
                } else {
                    back.run();
                }
            }
            case "CLOSE" -> player.closeInventory();
            default -> {
                // Unknown actions do nothing
            }
        }
    }
}
