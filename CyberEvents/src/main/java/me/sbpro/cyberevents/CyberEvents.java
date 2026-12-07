package me.sbpro.cyberevents;

import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import me.sbpro.cyberevents.commands.event.EventCommand;
import me.sbpro.cyberevents.warzone.CombatHook;
import me.sbpro.cyberevents.warzone.CombatWall;
import me.sbpro.cyberevents.warzone.SafeZoneListener;
import me.sbpro.cyberevents.warzone.SafeZoneManager;
import me.sbpro.cyberevents.warzone.WarzoneWand;

public final class CyberEvents extends JavaPlugin {

    private SafeZoneManager safeZones;
    private CombatHook combat;
    private CombatWall wall;
    private WarzoneWand wand;

    @Override
    public void onEnable() {
        safeZones = new SafeZoneManager(this);
        combat = new CombatHook(this);
        wall = new CombatWall(this);
        wand = new WarzoneWand(this);

        getServer().getPluginManager().registerEvents(new SafeZoneListener(this), this);
        getServer().getPluginManager().registerEvents(wall, this);
        getServer().getPluginManager().registerEvents(wand, this);

        EventCommand command = new EventCommand(this);
        PluginCommand eventCommand = getCommand("event");
        eventCommand.setExecutor(command);
        eventCommand.setTabCompleter(command);

        wall.start();
        wand.start();

        if (!combat.isAvailable()) {
            getLogger().warning("CyberCombat isn't installed, so nobody counts as in combat and the safe zone wall never shows.");
        }

        getLogger().info("CyberEvents has been enabled!");
    }

    @Override
    public void onDisable() {
        // Put the real blocks back for anyone looking at the fake wall
        if (wall != null) wall.clearAll();

        getLogger().info("CyberEvents has been disabled!");
    }

    public SafeZoneManager safeZones() {
        return safeZones;
    }

    public CombatHook combat() {
        return combat;
    }

    public CombatWall wall() {
        return wall;
    }

    public WarzoneWand wand() {
        return wand;
    }
}
