package me.sbpro.cyberrtp;

import org.bukkit.entity.Player;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.plugin.java.JavaPlugin;

import me.sbpro.cyberrtp.commands.rtp.admin.AdminRtpListener;
import me.sbpro.cyberrtp.commands.rtp.admin.AdminRtpMenuHolder;
import me.sbpro.cyberrtp.commands.rtp.RtpCommand;
import me.sbpro.cyberrtp.commands.rtp.RtpMenuHolder;
import me.sbpro.cyberrtp.commands.rtp.RtpMenuListener;
import me.sbpro.cyberrtp.config.RtpConfigManager;
import me.sbpro.cyberrtp.teleport.TeleportListener;
import me.sbpro.cyberrtp.teleport.TeleportTracker;
import me.sbpro.cyberrtp.teleport.TeleportUtility;

public final class CyberRTP extends JavaPlugin {

    private RtpConfigManager configManager;
    private TeleportUtility teleportUtility;
    private TeleportTracker tracker;

    @Override
    public void onEnable() {

        // Config
        configManager = new RtpConfigManager(this);
        configManager.load();

        // Teleporting
        teleportUtility = new TeleportUtility(this);
        tracker = new TeleportTracker(this);

        // Commands
        RtpCommand rtpCommand = new RtpCommand(this);
        getCommand("rtp").setExecutor(rtpCommand);
        getCommand("rtp").setTabCompleter(rtpCommand);

        // Listeners
        getServer().getPluginManager().registerEvents(tracker, this);
        getServer().getPluginManager().registerEvents(new TeleportListener(), this);
        getServer().getPluginManager().registerEvents(new RtpMenuListener(this), this);
        getServer().getPluginManager().registerEvents(new AdminRtpListener(this), this);
    }

    @Override
    public void onDisable() {
        if (tracker != null) {
            tracker.shutdown();
        }

        // Close open menus so nothing can be clicked while the plugin is gone
        for (Player player : getServer().getOnlinePlayers()) {
            InventoryHolder holder = player.getOpenInventory().getTopInventory().getHolder(false);
            if (holder instanceof RtpMenuHolder || holder instanceof AdminRtpMenuHolder) {
                player.closeInventory();
            }
        }
    }

    public void openAdmin(Player player) {
        player.openInventory(new AdminRtpMenuHolder(configManager).getInventory());
    }

    public RtpConfigManager configManager() {
        return configManager;
    }

    public TeleportUtility teleportUtility() {
        return teleportUtility;
    }

    public TeleportTracker tracker() {
        return tracker;
    }
}
