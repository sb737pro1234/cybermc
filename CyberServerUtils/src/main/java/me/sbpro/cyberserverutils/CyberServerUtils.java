package me.sbpro.cyberserverutils;

import org.bukkit.entity.Player;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.plugin.java.JavaPlugin;

import me.sbpro.cyberserverutils.clearing.BreedingListener;
import me.sbpro.cyberserverutils.clearing.ClearLockListener;
import me.sbpro.cyberserverutils.clearing.ClearManager;
import me.sbpro.cyberserverutils.commands.clearlag.ClearLagCommand;
import me.sbpro.cyberserverutils.commands.clearlag.SafeMobsMenuHolder;
import me.sbpro.cyberserverutils.commands.clearlag.SafeMobsMenuListener;
import me.sbpro.cyberserverutils.commands.server.ServerCommand;
import me.sbpro.cyberserverutils.commands.server.ServerConnector;
import me.sbpro.cyberserverutils.commands.server.ServerMenuHolder;
import me.sbpro.cyberserverutils.commands.server.ServerMenuListener;
import me.sbpro.cyberserverutils.commands.lag.LagCommand;
import me.sbpro.cyberserverutils.commands.reboot.RebootCommand;
import me.sbpro.cyberserverutils.commands.laggychunks.LagAlertTask;
import me.sbpro.cyberserverutils.commands.laggychunks.LaggyChunksCommand;
import me.sbpro.cyberserverutils.commands.laggychunks.LaggyChunksMenuHolder;
import me.sbpro.cyberserverutils.commands.laggychunks.LaggyChunksMenuListener;
import me.sbpro.cyberserverutils.commands.serverutils.ServerUtilsCommand;
import me.sbpro.cyberserverutils.lostitems.DeathDropListener;
import me.sbpro.cyberserverutils.lostitems.LostItemStore;
import me.sbpro.cyberserverutils.lostitems.LostItemsCommand;
import me.sbpro.cyberserverutils.lostitems.LostItemsListener;
import me.sbpro.cyberserverutils.lostitems.LostItemsMenuHolder;
import me.sbpro.cyberserverutils.maintenance.MaintenanceCommand;
import me.sbpro.cyberserverutils.maintenance.MaintenanceListener;
import me.sbpro.cyberserverutils.maintenance.MaintenanceManager;

public final class CyberServerUtils extends JavaPlugin {

    private ClearManager clearManager;
    private LostItemStore lostItems;
    private LagAlertTask lagAlerts;
    private MaintenanceManager maintenance;
    private RebootCommand rebootCommand;

    @Override
    public void onEnable() {

        // Config
        saveDefaultConfig();

        // Lost items (before clearing, which fills it)
        lostItems = new LostItemStore(this);
        lostItems.load(getConfig());

        // Entity clearing
        clearManager = new ClearManager(this);
        clearManager.start();

        // Maintenance (Cyber's own whitelist)
        maintenance = new MaintenanceManager(this);
        maintenance.load();

        // Chunk finder alerts
        lagAlerts = new LagAlertTask(this);
        lagAlerts.start();

        // Commands
        ServerUtilsCommand serverUtilsCommand = new ServerUtilsCommand(this);
        getCommand("serverutils").setExecutor(serverUtilsCommand);
        getCommand("serverutils").setTabCompleter(serverUtilsCommand);

        ClearLagCommand clearLagCommand = new ClearLagCommand(this);
        getCommand("clearlag").setExecutor(clearLagCommand);
        getCommand("clearlag").setTabCompleter(clearLagCommand);

        LaggyChunksCommand laggyChunksCommand = new LaggyChunksCommand(this);
        getCommand("laggychunks").setExecutor(laggyChunksCommand);
        getCommand("laggychunks").setTabCompleter(laggyChunksCommand);

        getCommand("lag").setExecutor(new LagCommand(this));

        rebootCommand = new RebootCommand(this);
        getCommand("reboot").setExecutor(rebootCommand);
        getCommand("reboot").setTabCompleter(rebootCommand);

        MaintenanceCommand maintenanceCommand = new MaintenanceCommand(this);
        getCommand("maintenance").setExecutor(maintenanceCommand);
        getCommand("maintenance").setTabCompleter(maintenanceCommand);

        LostItemsCommand lostItemsCommand = new LostItemsCommand(this);
        getCommand("lostitems").setExecutor(lostItemsCommand);
        getCommand("lostitems").setTabCompleter(lostItemsCommand);

        // Listeners
        getServer().getPluginManager().registerEvents(new BreedingListener(this), this);
        getServer().getPluginManager().registerEvents(new ClearLockListener(this), this);
        getServer().getPluginManager().registerEvents(new MaintenanceListener(this), this);
        getServer().getPluginManager().registerEvents(new DeathDropListener(this), this);
        getServer().getPluginManager().registerEvents(new LostItemsListener(this), this);
        getServer().getPluginManager().registerEvents(new LaggyChunksMenuListener(), this);
        getServer().getPluginManager().registerEvents(new SafeMobsMenuListener(), this);
        getServer().getPluginManager().registerEvents(new ServerMenuListener(this), this);

        // /server menu (sends players through the proxy)
        ServerConnector.register(this);
        getCommand("server").setExecutor(new ServerCommand());
    }

    @Override
    public void onDisable() {
        if (clearManager != null) {
            clearManager.stop();
        }
        if (lagAlerts != null) {
            lagAlerts.stop();
        }
        ServerConnector.unregister(this);

        // Close open menus so nothing can be clicked while the plugin is gone
        for (Player player : getServer().getOnlinePlayers()) {
            InventoryHolder holder = player.getOpenInventory().getTopInventory().getHolder(false);
            if (holder instanceof LostItemsMenuHolder || holder instanceof LaggyChunksMenuHolder
                    || holder instanceof SafeMobsMenuHolder || holder instanceof ServerMenuHolder) {
                player.closeInventory();
            }
        }
    }

    /** Reloads config.yml and restarts the clear timer and lag alerts with the new settings. */
    public void reload() {
        reloadConfig();
        lostItems.load(getConfig());
        clearManager.start();
        lagAlerts.start();
    }

    public boolean chunkFinderEnabled() {
        return getConfig().getBoolean("chunk-finder.enabled", true);
    }

    public ClearManager clearManager() {
        return clearManager;
    }

    public LostItemStore lostItems() {
        return lostItems;
    }

    public MaintenanceManager maintenance() {
        return maintenance;
    }

    public RebootCommand reboot() {
        return rebootCommand;
    }
}
