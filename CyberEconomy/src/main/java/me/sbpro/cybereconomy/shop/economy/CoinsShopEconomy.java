package me.sbpro.cybereconomy.shop.economy;

import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import me.sbpro.cybercoins.CyberCoins;
import me.sbpro.cybercoins.data.CoinManager;
import me.sbpro.cybereconomy.shop.config.PriceFormat;

/**
 * CyberCoins. Coins are whole numbers, so buy totals round up and sell totals round down.
 * Only loaded when CyberCoins is running.
 */
public final class CoinsShopEconomy extends ShopEconomy {

    private final CoinManager coins;

    private CoinsShopEconomy(CyberCoins plugin, String format, String friendlyName, PriceFormat priceFormat) {
        super("CYBERCOINS", format, friendlyName, priceFormat);
        this.coins = plugin.getCoinManager();
    }

    /** Takes a plain Plugin so callers never touch CyberCoins classes when it isn't installed. */
    public static ShopEconomy create(Plugin plugin, String format, String friendlyName, PriceFormat priceFormat) {
        return new CoinsShopEconomy((CyberCoins) plugin, format, friendlyName, priceFormat);
    }

    @Override
    public double balance(Player player) {
        return coins.getCoins(player.getUniqueId());
    }

    @Override
    public boolean withdraw(Player player, double amount) {
        long whole = (long) Math.ceil(amount);
        if (whole <= 0) return true;
        return coins.takeCoins(player.getUniqueId(), whole);
    }

    @Override
    public void deposit(Player player, double amount) {
        long whole = (long) Math.floor(amount);
        if (whole > 0) coins.addCoins(player.getUniqueId(), whole);
    }

    @Override
    public double round(double amount, boolean buying) {
        return buying ? Math.ceil(amount - 1e-9) : Math.floor(amount + 1e-9);
    }
}
