package me.sbpro.cybereconomyplus.trade;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import me.sbpro.cybereconomyplus.CyberEconomyPlus;
import me.sbpro.cybereconomyplus.Messages;

/**
 * Keeps the trade menu safe: only your own offer slots can be changed, the partner's copy and buttons can't,
 * and closing the menu, leaving, moving, interacting or running a command cancels the trade and returns items.
 */
public final class TradeListener implements Listener {

    private final CyberEconomyPlus plugin;

    public TradeListener(CyberEconomyPlus plugin) {
        this.plugin = plugin;
    }

    // =============================================================
    // Menu
    // =============================================================

    @EventHandler(priority = EventPriority.HIGH)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder(false) instanceof TradeMenuHolder menu)) return;
        if (!(event.getWhoClicked() instanceof Player player)) return;

        Trade trade = menu.trade();
        if (trade.isEnded()) {
            event.setCancelled(true);
            return;
        }

        // Double-click collecting could pull items out of the partner's copy
        if (event.getAction() == InventoryAction.COLLECT_TO_CURSOR) {
            event.setCancelled(true);
            return;
        }

        Inventory clicked = event.getClickedInventory();
        if (clicked == null) return;

        // Trade menu
        if (clicked == event.getView().getTopInventory()) {
            int slot = event.getSlot();
            if (TradeMenuHolder.isOwnSlot(slot)) {
                if (isEmpty(event.getCurrentItem()) && !isEmpty(incomingItem(event, player)) && partnerFull(player, menu)) {
                    event.setCancelled(true);
                    return;
                }
                trade.changed();
                return;
            }

            event.setCancelled(true);
            if (slot == TradeMenuHolder.ACCEPT_SLOT) {
                trade.toggleAccept(menu.side());
            } else if (slot == TradeMenuHolder.OWN_MONEY_SLOT) {
                trade.promptMoney(menu.side());
            }
            return;
        }

        // Own inventory: shift-click moves into the offer slots only
        if (event.isShiftClick()) {
            event.setCancelled(true);
            ItemStack current = event.getCurrentItem();
            if (isEmpty(current) || partnerFull(player, menu)) return;

            clicked.setItem(event.getSlot(), menu.addToOffer(current));
            trade.changed();
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDrag(InventoryDragEvent event) {
        if (!(event.getInventory().getHolder(false) instanceof TradeMenuHolder menu)) return;
        if (!(event.getWhoClicked() instanceof Player player)) return;

        Trade trade = menu.trade();
        if (trade.isEnded()) {
            event.setCancelled(true);
            return;
        }

        Inventory top = event.getView().getTopInventory();
        boolean touchesOffer = false;
        boolean fillsEmptySlot = false;
        for (int raw : event.getRawSlots()) {
            if (raw >= top.getSize()) continue;
            if (!TradeMenuHolder.isOwnSlot(raw)) {
                event.setCancelled(true);
                return;
            }
            touchesOffer = true;
            if (isEmpty(top.getItem(raw))) fillsEmptySlot = true;
        }

        if (fillsEmptySlot && partnerFull(player, menu)) {
            event.setCancelled(true);
            return;
        }
        if (touchesOffer) trade.changed();
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getInventory().getHolder(false) instanceof TradeMenuHolder menu)) return;
        if (!(event.getPlayer() instanceof Player player)) return;

        Trade trade = menu.trade();
        if (trade.isEnded() || menu.side().inputting()) return;
        trade.abort(player);
    }

    /**
     * prevent-adding-items-when-inventory-full: you can't fill more offer slots than your partner has empty
     * inventory slots.
     */
    private static boolean partnerFull(Player player, TradeMenuHolder menu) {
        Player partner = menu.side().partner().player();

        int empty = 0;
        for (ItemStack item : partner.getInventory().getStorageContents()) {
            if (isEmpty(item)) empty++;
        }
        if (menu.usedOfferSlots() < empty) return false;

        player.sendMessage(Messages.tradePartnerInventoryFull(partner.getName()));
        player.playSound(Messages.SOUND_ERROR);
        return true;
    }

    /** The item a click would put into the clicked slot (cursor, hotbar key or off-hand swap). */
    private static ItemStack incomingItem(InventoryClickEvent event, Player player) {
        if (event.getClick() == ClickType.NUMBER_KEY) {
            return player.getInventory().getItem(event.getHotbarButton());
        }
        if (event.getClick() == ClickType.SWAP_OFFHAND) {
            return player.getInventory().getItemInOffHand();
        }
        return event.getCursor();
    }

    private static boolean isEmpty(ItemStack item) {
        return item == null || item.getType().isAir();
    }

    // =============================================================
    // abort.move / abort.interact / abort.command
    // =============================================================

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        Trade trade = plugin.trades().trade(event.getPlayer());
        if (trade == null || trade.isEnded() || trade.inGracePeriod()) return;

        Location from = event.getFrom();
        Location to = event.getTo();
        if (from.getWorld() != to.getWorld() || from.distanceSquared(to) != 0) {
            trade.abort(null);
        }
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        Trade trade = plugin.trades().trade(event.getPlayer());
        if (trade == null || trade.isEnded() || trade.inGracePeriod()) return;

        event.setCancelled(true);
        trade.abort(null);
    }

    @EventHandler
    public void onCommand(PlayerCommandPreprocessEvent event) {
        Trade trade = plugin.trades().trade(event.getPlayer());
        if (trade == null || trade.isEnded()) return;

        event.setCancelled(true);
        trade.abort(null);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.trades().quit(event.getPlayer());
    }
}
