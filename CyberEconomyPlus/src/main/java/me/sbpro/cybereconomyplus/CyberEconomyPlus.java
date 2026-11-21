package me.sbpro.cybereconomyplus;

import net.milkbowl.vault.economy.Economy;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import me.sbpro.cybereconomyplus.auction.AuctionCommand;
import me.sbpro.cybereconomyplus.auction.AuctionDatabase;
import me.sbpro.cybereconomyplus.auction.AuctionListener;
import me.sbpro.cybereconomyplus.auction.AuctionManager;
import me.sbpro.cybereconomyplus.auction.AuctionMenu;
import me.sbpro.cybereconomyplus.pay.PayCommand;
import me.sbpro.cybereconomyplus.trade.TradeCommand;
import me.sbpro.cybereconomyplus.trade.TradeListener;
import me.sbpro.cybereconomyplus.trade.TradeManager;
import me.sbpro.cybereconomyplus.util.ConfirmMenu;
import me.sbpro.cybereconomyplus.util.ConfirmMenuListener;
import me.sbpro.cybereconomyplus.withdraw.MoneyNoteListener;
import me.sbpro.cybereconomyplus.withdraw.MoneyNoteManager;
import me.sbpro.cybereconomyplus.withdraw.WithdrawCommand;

public final class CyberEconomyPlus extends JavaPlugin {

    private Economy economy;
    private TradeManager trades;
    private AuctionManager auctions;
    private MoneyNoteManager moneyNotes;

    @Override
    public void onEnable() {
        economy = setupEconomy();
        if (economy == null) {
            getLogger().severe("No Vault economy provider found. Disabling CyberEconomyPlus.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        AuctionDatabase database = new AuctionDatabase(this);
        if (!database.open()) {
            getLogger().severe("The auction database could not be opened. Disabling CyberEconomyPlus.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        trades = new TradeManager(this);
        auctions = new AuctionManager(this, database);
        moneyNotes = new MoneyNoteManager(this);

        TradeCommand tradeCommand = new TradeCommand(this);
        getCommand("trade").setExecutor(tradeCommand);
        getCommand("trade").setTabCompleter(tradeCommand);

        AuctionCommand auctionCommand = new AuctionCommand(this);
        getCommand("ah").setExecutor(auctionCommand);
        getCommand("ah").setTabCompleter(auctionCommand);

        WithdrawCommand withdrawCommand = new WithdrawCommand(this);
        getCommand("withdraw").setExecutor(withdrawCommand);
        getCommand("withdraw").setTabCompleter(withdrawCommand);

        PayCommand payCommand = new PayCommand(this);
        getCommand("pay").setExecutor(payCommand);
        getCommand("pay").setTabCompleter(payCommand);

        getServer().getPluginManager().registerEvents(new ConfirmMenuListener(), this);
        getServer().getPluginManager().registerEvents(new TradeListener(this), this);
        getServer().getPluginManager().registerEvents(new AuctionListener(this), this);
        getServer().getPluginManager().registerEvents(new MoneyNoteListener(this), this);

        trades.start();
        auctions.start();
    }

    @Override
    public void onDisable() {
        // Give every open trade's items back before the server stops
        if (trades != null) {
            trades.abortAll();
            trades.save();
        }

        // Close auction and confirm menus so nothing can be clicked while the plugin is gone
        for (Player player : Bukkit.getOnlinePlayers()) {
            Object holder = player.getOpenInventory().getTopInventory().getHolder(false);
            if (holder instanceof AuctionMenu || holder instanceof ConfirmMenu) {
                player.closeInventory();
            }
        }

        if (auctions != null) auctions.close();
        if (moneyNotes != null) moneyNotes.save();
    }

    private Economy setupEconomy() {
        if (getServer().getPluginManager().getPlugin("Vault") == null) return null;

        RegisteredServiceProvider<Economy> provider = getServer().getServicesManager().getRegistration(Economy.class);
        return provider == null ? null : provider.getProvider();
    }

    public Economy economy() {
        return economy;
    }

    public TradeManager trades() {
        return trades;
    }

    public AuctionManager auctions() {
        return auctions;
    }

    public MoneyNoteManager moneyNotes() {
        return moneyNotes;
    }
}
