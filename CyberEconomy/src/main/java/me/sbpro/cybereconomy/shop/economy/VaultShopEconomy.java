package me.sbpro.cybereconomy.shop.economy;

import net.milkbowl.vault.economy.Economy;

import org.bukkit.entity.Player;

import me.sbpro.cybereconomy.shop.config.PriceFormat;

/** Vault money. Prices are rounded to 2 decimal places. */
public final class VaultShopEconomy extends ShopEconomy {

    private final Economy economy;

    public VaultShopEconomy(Economy economy, String format, String friendlyName, PriceFormat priceFormat) {
        super("VAULT", format, friendlyName, priceFormat);
        this.economy = economy;
    }

    @Override
    public double balance(Player player) {
        return economy.getBalance(player);
    }

    @Override
    public boolean withdraw(Player player, double amount) {
        if (amount <= 0) return true;
        if (!economy.has(player, amount)) return false;
        return economy.withdrawPlayer(player, amount).transactionSuccess();
    }

    @Override
    public void deposit(Player player, double amount) {
        if (amount > 0) economy.depositPlayer(player, amount);
    }

    @Override
    public double round(double amount, boolean buying) {
        return Math.round(amount * 100D) / 100D;
    }
}
