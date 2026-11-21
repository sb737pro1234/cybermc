package me.sbpro.cybereconomyplus.auction;

import org.bukkit.inventory.InventoryHolder;

/** Marker for every auction house menu (browse, confirm, your items). Nothing in them can be moved. */
public interface AuctionMenu extends InventoryHolder {

    /** Redraws the menu (called every second while open so timers count down). */
    void render();
}
