package me.sbpro.cybereconomy.shop.economy;

import org.bukkit.entity.Player;

import me.sbpro.cybereconomy.shop.config.PriceFormat;

/** A currency the shop can use (Vault money or CyberCoins). */
public abstract class ShopEconomy {

    private final String id;
    private final String format;
    private final String friendlyName;
    private final PriceFormat priceFormat;

    protected ShopEconomy(String id, String format, String friendlyName, PriceFormat priceFormat) {
        this.id = id;
        this.format = format;
        this.friendlyName = friendlyName;
        this.priceFormat = priceFormat;
    }

    /** VAULT or CYBERCOINS */
    public String id() {
        return id;
    }

    /** "money" / "coins", used in "You do not have enough money." */
    public String friendlyName() {
        return friendlyName;
    }

    /** 1234.5 -> "$1,234" (with the config's currency format and abbreviations) */
    public String format(double amount) {
        return format.replace("%price%", priceFormat.number(amount));
    }

    /**
     * For messages that add their own "$ ": Vault money is just the number without commas ("1234"),
     * other currencies keep their format ("30 Coins").
     */
    public String plain(double amount) {
        return id.equals("VAULT") ? priceFormat.number(amount, false) : formatUngrouped(amount);
    }

    /** Like {@link #format(double)} without thousands separators ("$1200"). */
    public String formatUngrouped(double amount) {
        return format.replace("%price%", priceFormat.number(amount, false));
    }

    public abstract double balance(Player player);

    /** Takes the amount, returns false (and takes nothing) if the player can't afford it. */
    public abstract boolean withdraw(Player player, double amount);

    public abstract void deposit(Player player, double amount);

    /** Rounds a total price for this currency. Buying rounds up and selling rounds down for whole-number currencies. */
    public abstract double round(double amount, boolean buying);
}
