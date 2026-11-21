package me.sbpro.cybereconomyplus.trade;

import java.util.List;

import net.milkbowl.vault.economy.Economy;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import me.sbpro.cybereconomyplus.Messages;
import me.sbpro.cybereconomyplus.Settings;
import me.sbpro.cybereconomyplus.util.MenuItems;
import me.sbpro.cybereconomyplus.util.MoneyFormat;

/**
 * An open trade between two players. When both accept, a countdown starts ({@link Settings#TRADE_CONFIRM_SECONDS});
 * any change to either offer cancels both accepts. Money is checked and moved through Vault when it completes.
 */
public final class Trade {

    private final TradeManager manager;
    private final TradeSide one;
    private final TradeSide two;

    private boolean ended;
    /** Seconds left before completing, or -1 if not counting down. */
    private int countdown = -1;
    private boolean renderQueued;
    /** When the menus last opened; moving/interacting/commands only cancel the trade after a short grace period. */
    private long prepTime = System.currentTimeMillis();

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

    public TradeSide side(Player player) {
        return one.player().getUniqueId().equals(player.getUniqueId()) ? one : two;
    }

    List<TradeSide> sides() {
        return List.of(one, two);
    }

    public boolean isEnded() {
        return ended;
    }

    /** True while abort.move / abort.interact / abort.command are still ignored after opening. */
    public boolean inGracePeriod() {
        return System.currentTimeMillis() - prepTime < Settings.TRADE_ABORT_GRACE_MILLIS;
    }

    public int countdown() {
        return countdown;
    }

    TradeManager manager() {
        return manager;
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

        if (one.accepted() && two.accepted()) {
            countdown = Settings.TRADE_CONFIRM_SECONDS;
        } else {
            countdown = -1;
        }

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
    // Money input
    // =============================================================

    /** Closes the menu and asks for an amount in chat; the trade stays open meanwhile. */
    public void promptMoney(TradeSide side) {
        changed();
        side.inputting(true);

        Player player = side.player();
        Economy economy = manager.plugin().economy();
        player.closeInventory();
        player.sendMessage(Messages.tradeMoneyPrompt(side.money(), economy.getBalance(player)));

        manager.plugin().chatInput().await(player, text -> {
            if (ended) return;
            side.inputting(false);

            if (!text.equalsIgnoreCase("cancel")) {
                double balance = economy.getBalance(player);
                Double amount = text.trim().equals("0") ? Double.valueOf(0) : MoneyFormat.parse(text);

                if (amount == null) {
                    player.sendMessage(Messages.TRADE_MONEY_INVALID);
                    player.playSound(Messages.SOUND_ERROR);
                } else if (amount > balance) {
                    player.sendMessage(Messages.tradeMoneyTooMuch(balance));
                    player.playSound(Messages.SOUND_ERROR);
                } else {
                    side.money(amount);
                    player.sendMessage(Messages.tradeMoneySet(amount));
                }
            }

            prepTime = System.currentTimeMillis();
            player.openInventory(side.menu().getInventory());
            changed();
        });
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
            manager.plugin().chatInput().cancel(player);
            List<ItemStack> items = side.menu().takeOffer();

            if (player != closer) closeMenu(player);
            if (player.isOnline() && !items.isEmpty()) MenuItems.giveOrDrop(player, items.toArray(ItemStack[]::new));
            else if (!items.isEmpty()) dropAt(player, items);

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

        if (!transferMoney()) {
            MenuItems.giveOrDrop(one.player(), oneItems.toArray(ItemStack[]::new));
            MenuItems.giveOrDrop(two.player(), twoItems.toArray(ItemStack[]::new));
            for (TradeSide side : sides()) {
                side.player().sendMessage(Messages.TRADE_MONEY_FAILED);
                side.player().playSound(Messages.SOUND_ERROR);
            }
            return;
        }

        MenuItems.giveOrDrop(two.player(), oneItems.toArray(ItemStack[]::new));
        MenuItems.giveOrDrop(one.player(), twoItems.toArray(ItemStack[]::new));

        one.player().sendMessage(Messages.tradeCompleted(two.player().getName()));
        two.player().sendMessage(Messages.tradeCompleted(one.player().getName()));
        one.player().playSound(Messages.SOUND_SUCCESS);
        two.player().playSound(Messages.SOUND_SUCCESS);
    }

    /** Takes both offers first, then pays them out. Rolls back if any step fails. */
    private boolean transferMoney() {
        Economy economy = manager.plugin().economy();
        Player first = one.player();
        Player second = two.player();

        if (one.money() > 0 && !economy.has(first, one.money())) return false;
        if (two.money() > 0 && !economy.has(second, two.money())) return false;

        if (one.money() > 0 && !economy.withdrawPlayer(first, one.money()).transactionSuccess()) return false;
        if (two.money() > 0 && !economy.withdrawPlayer(second, two.money()).transactionSuccess()) {
            if (one.money() > 0) economy.depositPlayer(first, one.money());
            return false;
        }

        if (one.money() > 0) economy.depositPlayer(second, one.money());
        if (two.money() > 0) economy.depositPlayer(first, two.money());
        return true;
    }

    private void closeMenu(Player player) {
        if (player.getOpenInventory().getTopInventory().getHolder(false) instanceof TradeMenuHolder menu
                && menu.trade() == this) {
            player.closeInventory();
        }
    }

    private static void dropAt(Player player, List<ItemStack> items) {
        items.forEach(item -> player.getWorld().dropItemNaturally(player.getLocation(), item));
    }
}
