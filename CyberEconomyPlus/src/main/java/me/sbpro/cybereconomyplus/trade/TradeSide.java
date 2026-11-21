package me.sbpro.cybereconomyplus.trade;

import org.bukkit.entity.Player;

/** One player's half of a trade: their menu and accept state. */
public final class TradeSide {

    private final Player player;
    private TradeSide partner;
    private TradeMenuHolder menu;
    private boolean accepted;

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

    public boolean accepted() {
        return accepted;
    }

    void accepted(boolean accepted) {
        this.accepted = accepted;
    }
}
