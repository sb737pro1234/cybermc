package me.sbpro.cybereconomy.shop.menu;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import me.sbpro.cybereconomy.shop.ShopManager;

/** Sends clicks to the open shop menu, with the config's click cooldown. */
public final class ShopMenuListener implements Listener {

    private final ShopManager shop;
    private final Map<UUID, Long> lastClick = new HashMap<>();

    public ShopMenuListener(ShopManager shop) {
        this.shop = shop;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder(false) instanceof ShopMenu menu)) return;
        if (!(event.getWhoClicked() instanceof Player player)) return;

        if (menu.allowsItems()) {
            menu.click(event);
            return;
        }

        event.setCancelled(true);
        if (event.getClickedInventory() != event.getView().getTopInventory()) return;

        long now = System.currentTimeMillis();
        Long last = lastClick.get(player.getUniqueId());
        if (last != null && now - last < shop.settings().clickCooldown) return;
        lastClick.put(player.getUniqueId(), now);

        menu.click(event);
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (!(event.getInventory().getHolder(false) instanceof ShopMenu menu)) return;

        if (!(menu instanceof SellMenu sellMenu)) {
            event.setCancelled(true);
            return;
        }
        for (int rawSlot : event.getRawSlots()) {
            if (sellMenu.isButtonSlot(rawSlot)) {
                event.setCancelled(true);
                return;
            }
        }
        sellMenu.queueRefresh();
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getInventory().getHolder(false) instanceof ShopMenu menu) menu.closed();
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        lastClick.remove(event.getPlayer().getUniqueId());
    }
}
