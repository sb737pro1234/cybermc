package me.sbpro.cybereconomyplus.trade;

import org.bukkit.entity.Player;

/** One player's half of a trade: their menu, money offer and accept state. */
public final class TradeSide {

    private final Player player;
    private TradeSide partner;
    private TradeMenuHolder menu;

    private double money;
    private boolean accepted;
    /** True while the player is typing a money amount in chat (their menu is closed but the trade stays open). */
    private boolean inputting;

    TradeSide(Player player) {
        this.player = player;
    }

    public Player player() {
        return player;
    }

    public TradeSide partner() {
        return partner;
    }

    void partner(TradeSide partner) {
        this.partner = partner;
    }

    public TradeMenuHolder menu() {
        return menu;
    }

    void menu(TradeMenuHolder menu) {
        this.menu = menu;
    }

    public double money() {
        return money;
    }

    void money(double money) {
        this.money = money;
    }

    public boolean accepted() {
        return accepted;
    }

    void accepted(boolean accepted) {
        this.accepted = accepted;
    }

    public boolean inputting() {
        return inputting;
    }

    void inputting(boolean inputting) {
        this.inputting = inputting;
    }
}
