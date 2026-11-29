package me.sbpro.cybereconomy.shop.menu;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.InventoryHolder;

/** Every shop menu. Only the /sell menu lets items be moved. */
public interface ShopMenu extends InventoryHolder {

    Player viewer();

    void open();

    /** Called for every click while this menu is open (the event is already cancelled unless {@link #allowsItems()}). */
    void click(InventoryClickEvent event);

    /** True for menus players put items into (/sell). */
    default boolean allowsItems() {
        return false;
    }

    default void closed() {}
}
