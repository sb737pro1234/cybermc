package me.sbpro.cybereconomyplus.trade;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import me.sbpro.cybereconomyplus.Messages;
import me.sbpro.cybereconomyplus.util.MenuItems;

/**
 * One player's trade menu (each player has their own). Left side = your offer (real items you can move),
 * right side = a read-only copy of your partner's offer. Top row holds the accept buttons and money.
 *
 * <pre>
 *  [ACCEPT][YOU ][$YOU][ -- ][ || ][ -- ][$THEM][THEM][STATUS]
 *  [ own  ][ own][ own][ own][ || ][ ptn][ ptn ][ ptn][ ptn  ]   x5 rows
 * </pre>
 */
public final class TradeMenuHolder implements InventoryHolder {

    public static final int SIZE = 54;

    public static final int ACCEPT_SLOT = 0;
    public static final int OWN_HEAD_SLOT = 1;
    public static final int OWN_MONEY_SLOT = 2;
    public static final int PARTNER_MONEY_SLOT = 6;
    public static final int PARTNER_HEAD_SLOT = 7;
    public static final int PARTNER_STATUS_SLOT = 8;

    private static final int[] FILLER_SLOTS = {3, 5};
    private static final int[] DIVIDER_SLOTS = {4, 13, 22, 31, 40, 49};
    public static final int[] OWN_SLOTS = {9, 10, 11, 12, 18, 19, 20, 21, 27, 28, 29, 30, 36, 37, 38, 39, 45, 46, 47, 48};
    public static final int[] PARTNER_SLOTS = {14, 15, 16, 17, 23, 24, 25, 26, 32, 33, 34, 35, 41, 42, 43, 44, 50, 51, 52, 53};

    private final Trade trade;
    private final TradeSide side;
    private final Inventory inventory;

    TradeMenuHolder(Trade trade, TradeSide side) {
        this.trade = trade;
        this.side = side;
        this.inventory = Bukkit.createInventory(this, SIZE, Messages.tradeMenuTitle(side.partner().player().getName()));

        for (int slot : FILLER_SLOTS) inventory.setItem(slot, MenuItems.filler());
        for (int slot : DIVIDER_SLOTS) inventory.setItem(slot, MenuItems.divider());
    }

    public static boolean isOwnSlot(int slot) {
        for (int own : OWN_SLOTS) {
            if (own == slot) return true;
        }
        return false;
    }

    /** Redraws the buttons, money and the copy of the partner's items. Your own offer slots are never touched. */
    public void render() {
        Player player = side.player();
        TradeSide partner = side.partner();
        String partnerName = partner.player().getName();
        double balance = trade.manager().plugin().economy().getBalance(player);

        ItemStack accept = side.accepted()
                ? MenuItems.item(Messages.TRADE_ACCEPTED_MATERIAL, Messages.tradeAcceptedName(), Messages.tradeAcceptedLore(trade.countdown()))
                : MenuItems.item(Messages.TRADE_NOT_ACCEPTED_MATERIAL, Messages.tradeAcceptName(), Messages.tradeAcceptLore());
        if (trade.countdown() > 0) accept.setAmount(trade.countdown());
        inventory.setItem(ACCEPT_SLOT, accept);

        inventory.setItem(OWN_HEAD_SLOT, MenuItems.head(player, Messages.tradeOwnHeadName(), Messages.tradeOwnHeadLore()));
        inventory.setItem(OWN_MONEY_SLOT, MenuItems.item(Messages.TRADE_MONEY_MATERIAL,
                Messages.tradeOwnMoneyName(), Messages.tradeOwnMoneyLore(side.money(), balance)));

        inventory.setItem(PARTNER_MONEY_SLOT, MenuItems.item(Messages.TRADE_MONEY_MATERIAL,
                Messages.tradePartnerMoneyName(partnerName), Messages.tradePartnerMoneyLore(partner.money())));
        inventory.setItem(PARTNER_HEAD_SLOT, MenuItems.head(partner.player(),
                Messages.tradePartnerHeadName(partnerName), Messages.tradePartnerHeadLore(partnerName)));
        inventory.setItem(PARTNER_STATUS_SLOT, MenuItems.item(
                partner.accepted() ? Messages.TRADE_ACCEPTED_MATERIAL : Messages.TRADE_NOT_ACCEPTED_MATERIAL,
                Messages.tradePartnerStatusName(partnerName, partner.accepted()),
                Messages.tradePartnerStatusLore(partnerName, partner.accepted())));

        Inventory partnerInventory = partner.menu().getInventory();
        for (int i = 0; i < OWN_SLOTS.length; i++) {
            ItemStack item = partnerInventory.getItem(OWN_SLOTS[i]);
            inventory.setItem(PARTNER_SLOTS[i], item == null ? null : item.clone());
        }
    }

    /**
     * Shift-click from the player's inventory: merges into matching offer stacks, then fills empty offer slots.
     * Returns what didn't fit (or null).
     */
    ItemStack addToOffer(ItemStack item) {
        ItemStack moving = item.clone();

        for (int slot : OWN_SLOTS) {
            ItemStack existing = inventory.getItem(slot);
            if (existing == null || !existing.isSimilar(moving)) continue;

            int space = existing.getMaxStackSize() - existing.getAmount();
            if (space <= 0) continue;

            int moved = Math.min(space, moving.getAmount());
            existing.setAmount(existing.getAmount() + moved);
            inventory.setItem(slot, existing);
            moving.setAmount(moving.getAmount() - moved);
            if (moving.getAmount() <= 0) return null;
        }

        for (int slot : OWN_SLOTS) {
            if (inventory.getItem(slot) == null) {
                inventory.setItem(slot, moving);
                return null;
            }
        }
        return moving;
    }

    /** Number of offer slots with an item in them. */
    int usedOfferSlots() {
        int used = 0;
        for (int slot : OWN_SLOTS) {
            ItemStack item = inventory.getItem(slot);
            if (item != null && !item.getType().isAir()) used++;
        }
        return used;
    }

    /** Removes and returns every offered item. */
    List<ItemStack> takeOffer() {
        List<ItemStack> items = new ArrayList<>();
        for (int slot : OWN_SLOTS) {
            ItemStack item = inventory.getItem(slot);
            if (item != null && !item.getType().isAir()) items.add(item);
            inventory.setItem(slot, null);
        }
        return items;
    }

    public Trade trade() {
        return trade;
    }

    public TradeSide side() {
        return side;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
