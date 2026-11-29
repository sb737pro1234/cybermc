package me.sbpro.cybereconomy.shop.menu;

import java.util.HashMap;
import java.util.Map;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import me.sbpro.cybereconomy.Messages;
import me.sbpro.cybereconomy.shop.ShopManager;
import me.sbpro.cybereconomy.shop.ShopSection;
import me.sbpro.cybereconomy.shop.config.NavBar;
import me.sbpro.cybereconomy.shop.config.ShopSettings;

/** /shop: one item per section. */
public final class MainMenu implements ShopMenu {

    private final ShopManager shop;
    private final Player player;
    private final Inventory inventory;
    private Map<Integer, ShopSection> sections = Map.of();
    private Map<Integer, String> navActions = new HashMap<>();

    public MainMenu(ShopManager shop, Player player) {
        this.shop = shop;
        this.player = player;
        this.inventory = Bukkit.createInventory(this, shop.settings().mainMenuRows * 9, Messages.SHOP_MAIN_TITLE);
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
        ShopSettings settings = shop.settings();
        NavBar nav = settings.mainMenuNav;
        int contentSlots = inventory.getSize() - (nav.enabled() ? 9 : 0);

        ItemStack fill = shop.menuItem(settings.mainMenuFill, Map.of(), player, "main-menu.fill-item");
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            inventory.setItem(slot, fill == null ? null : fill.clone());
        }

        sections = shop.mainMenuSections(player, contentSlots);
        sections.forEach((slot, section) -> inventory.setItem(slot, shop.sectionIcon(player, section)));

        navActions = nav.render(inventory, player, 0, 1,
                shop.placeholders(player, shop.defaultEconomy(), 0, 1), fill, shop.logger());
    }

    @Override
    public void click(InventoryClickEvent event) {
        if (event.getClickedInventory() != inventory) return;

        String action = navActions.get(event.getSlot());
        if (action != null) {
            if (action.equals("BACK") || action.equals("CLOSE")) player.closeInventory();
            return;
        }

        ShopSection section = sections.get(event.getSlot());
        if (section == null || section.displayItem()) return;

        player.playSound(Messages.SOUND_CLICK);
        shop.openSection(player, section, 0, () -> shop.openMain(player));
    }
}
