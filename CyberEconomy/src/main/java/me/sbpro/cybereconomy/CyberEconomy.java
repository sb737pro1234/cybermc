package me.sbpro.cybereconomy;

import net.milkbowl.vault.economy.Economy;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import me.sbpro.cybereconomy.auction.AuctionCommand;
import me.sbpro.cybereconomy.auction.AuctionDatabase;
import me.sbpro.cybereconomy.auction.AuctionListener;
import me.sbpro.cybereconomy.auction.AuctionManager;
import me.sbpro.cybereconomy.auction.AuctionMenu;
import me.sbpro.cybereconomy.pay.PayCommand;
import me.sbpro.cybereconomy.shop.CyberEconomyCommand;
import me.sbpro.cybereconomy.shop.SellCommand;
import me.sbpro.cybereconomy.shop.ShopCommand;
import me.sbpro.cybereconomy.shop.ShopManager;
import me.sbpro.cybereconomy.shop.WorthCommand;
import me.sbpro.cybereconomy.shop.menu.ShopMenuListener;
import me.sbpro.cybereconomy.trade.TradeCommand;
import me.sbpro.cybereconomy.trade.TradeListener;
import me.sbpro.cybereconomy.trade.TradeManager;
import me.sbpro.cybereconomy.util.ConfirmMenu;
import me.sbpro.cybereconomy.util.ConfirmMenuListener;
import me.sbpro.cybereconomy.withdraw.BankNoteCommand;
import me.sbpro.cybereconomy.withdraw.MoneyNoteListener;
import me.sbpro.cybereconomy.withdraw.MoneyNoteManager;
import me.sbpro.cybereconomy.withdraw.WithdrawCommand;

public final class CyberEconomy extends JavaPlugin {

    private Economy economy;
    private TradeManager trades;
    private AuctionManager auctions;
    private MoneyNoteManager moneyNotes;
    private ShopManager shop;

    @Override
    public void onEnable() {
        economy = setupEconomy();
        if (economy == null) {
            getLogger().severe("No Vault economy provider found. Disabling CyberEconomy.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        AuctionDatabase database = new AuctionDatabase(this);
        if (!database.open()) {
            getLogger().severe("The auction database could not be opened. Disabling CyberEconomy.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        trades = new TradeManager(this);
        auctions = new AuctionManager(this, database);
        moneyNotes = new MoneyNoteManager(this);

        shop = new ShopManager(this);
        if (!shop.load()) getLogger().severe("The shop could not be loaded, fix the error above and use /cybereconomy reload.");

        TradeCommand tradeCommand = new TradeCommand(this);
        getCommand("trade").setExecutor(tradeCommand);
        getCommand("trade").setTabCompleter(tradeCommand);

        AuctionCommand auctionCommand = new AuctionCommand(this);
        getCommand("ah").setExecutor(auctionCommand);
        getCommand("ah").setTabCompleter(auctionCommand);

        WithdrawCommand withdrawCommand = new WithdrawCommand(this);
        getCommand("withdraw").setExecutor(withdrawCommand);
        getCommand("withdraw").setTabCompleter(withdrawCommand);

        BankNoteCommand bankNoteCommand = new BankNoteCommand(this);
        getCommand("banknote").setExecutor(bankNoteCommand);
        getCommand("banknote").setTabCompleter(bankNoteCommand);

        PayCommand payCommand = new PayCommand(this);
        getCommand("pay").setExecutor(payCommand);
        getCommand("pay").setTabCompleter(payCommand);

        ShopCommand shopCommand = new ShopCommand(shop);
        getCommand("shop").setExecutor(shopCommand);
        getCommand("shop").setTabCompleter(shopCommand);

        SellCommand sellCommand = new SellCommand(shop);
        getCommand("sell").setExecutor(sellCommand);
        getCommand("sell").setTabCompleter(sellCommand);

        WorthCommand worthCommand = new WorthCommand(shop);
        getCommand("worth").setExecutor(worthCommand);
        getCommand("worth").setTabCompleter(worthCommand);

        CyberEconomyCommand cyberEconomyCommand = new CyberEconomyCommand(shop);
        getCommand("cybereconomy").setExecutor(cyberEconomyCommand);
        getCommand("cybereconomy").setTabCompleter(cyberEconomyCommand);

        getServer().getPluginManager().registerEvents(new ConfirmMenuListener(), this);
        getServer().getPluginManager().registerEvents(new ShopMenuListener(shop), this);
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

        // Close shop menus first so /sell menus sell (or give back) their items
        if (shop != null) {
            shop.closeMenus();
            shop.unregisterPermissions();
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

    public ShopManager shop() {
        return shop;
    }

    public MoneyNoteManager moneyNotes() {
        return moneyNotes;
    }
}
