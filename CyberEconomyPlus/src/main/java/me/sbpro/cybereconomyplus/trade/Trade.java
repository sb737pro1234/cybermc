package me.sbpro.cybereconomyplus.trade;

import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import me.sbpro.cybereconomyplus.Messages;
import me.sbpro.cybereconomyplus.Settings;
import me.sbpro.cybereconomyplus.util.MenuItems;

/**
 * An open item trade between two players. When both accept, a countdown starts ({@link Settings#TRADE_CONFIRM_SECONDS});
 * any change to either offer cancels both accepts.
 */
public final class Trade {

    private final TradeManager manager;
    private final TradeSide one;
    private final TradeSide two;

    private boolean ended;
    /** Seconds left before completing, or -1 if not counting down. */
    private int countdown = -1;
    private boolean renderQueued;
    /** When the menus opened; moving/interacting/commands only cancel the trade after a short grace period. */
    private final long openedAt = System.currentTimeMillis();

    Trade(TradeManager manager, Player first, Player second) {
        this.manager = manager;
        this.one = new TradeSide(first);
        this.two = new TradeSide(second);
        one.partner(two);
        two.partner(one);
        one.menu(new TradeMenuHolder(this, one));
        two.menu(new TradeMenuHolder(this, two));
    }

    void open() {
        render();
        one.player().openInventory(one.menu().getInventory());
        two.player().openInventory(two.menu().getInventory());
    }

    List<TradeSide> sides() {
        return List.of(one, two);
    }

    public boolean isEnded() {
        return ended;
    }

    /** True while abort.move / abort.interact are still ignored after opening. */
    public boolean inGracePeriod() {
        return System.currentTimeMillis() - openedAt < Settings.TRADE_ABORT_GRACE_MILLIS;
    }

    public int countdown() {
        return countdown;
    }

    // =============================================================
    // Changes / accepting
    // =============================================================

    /** Something in an offer changed: un-accept both players and redraw next tick (after the click has applied). */
    public void changed() {
        one.accepted(false);
        two.accepted(false);
        countdown = -1;
        queueRender();
    }

    private void queueRender() {
        if (renderQueued) return;
        renderQueued = true;
        Bukkit.getScheduler().runTask(manager.plugin(), () -> {
            renderQueued = false;
            if (!ended) render();
        });
    }

    void render() {
        one.menu().render();
        two.menu().render();
    }

    public void toggleAccept(TradeSide side) {
        side.accepted(!side.accepted());
        countdown = one.accepted() && two.accepted() ? Settings.TRADE_CONFIRM_SECONDS : -1;

        one.player().playSound(Messages.SOUND_CLICK);
        two.player().playSound(Messages.SOUND_CLICK);
        render();
    }

    /** Called every second by the TradeManager. */
    void tick() {
        if (ended || countdown < 0) return;

        countdown--;
        if (countdown <= 0) {
            complete();
            return;
        }

        one.player().playSound(Messages.SOUND_COUNTDOWN);
        two.player().playSound(Messages.SOUND_COUNTDOWN);
        render();
    }

    // =============================================================
    // Ending
    // =============================================================

    /**
     * Cancels the trade and gives everyone their own items back.
     * {@code closer} is a player whose menu is already closing (null if none).
     */
    public void abort(Player closer) {
        if (ended) return;
        ended = true;
        manager.remove(this);

        for (TradeSide side : sides()) {
            Player player = side.player();
            List<ItemStack> items = side.menu().takeOffer();

            if (player != closer) closeMenu(player);
            if (!items.isEmpty()) MenuItems.giveOrDrop(player, items.toArray(ItemStack[]::new));

            player.sendMessage(Messages.tradeCancelled(side.partner().player().getName()));
            player.playSound(Messages.SOUND_ERROR);
        }
    }

    private void complete() {
        if (ended) return;
        ended = true;
        manager.remove(this);

        List<ItemStack> oneItems = one.menu().takeOffer();
        List<ItemStack> twoItems = two.menu().takeOffer();
        closeMenu(one.player());
        closeMenu(two.player());

        MenuItems.giveOrDrop(two.player(), oneItems.toArray(ItemStack[]::new));
        MenuItems.giveOrDrop(one.player(), twoItems.toArray(ItemStack[]::new));

        one.player().sendMessage(Messages.tradeCompleted(two.player().getName()));
        two.player().sendMessage(Messages.tradeCompleted(one.player().getName()));
        one.player().playSound(Messages.SOUND_SUCCESS);
        two.player().playSound(Messages.SOUND_SUCCESS);
    }

    private void closeMenu(Player player) {
        if (player.getOpenInventory().getTopInventory().getHolder(false) instanceof TradeMenuHolder menu
                && menu.trade() == this) {
            player.closeInventory();
        }
    }
}
