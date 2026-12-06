package me.sbpro.dimensionlock;

import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import me.sbpro.dimensionlock.commands.dimensions.DimensionsCommand;
import me.sbpro.dimensionlock.dimension.BossBarManager;
import me.sbpro.dimensionlock.dimension.DimensionManager;
import me.sbpro.dimensionlock.dimension.ReturnLocations;
import me.sbpro.dimensionlock.listeners.LockListener;
import me.sbpro.dimensionlock.menu.MenuListener;

public final class SBProDimensionLock extends JavaPlugin {

    private ReturnLocations returns;
    private DimensionManager dimensions;
    private BossBarManager bossBars;
    private LockListener locks;

    @Override
    public void onEnable() {
        returns = new ReturnLocations(this);
        locks = new LockListener(this);
        dimensions = new DimensionManager(this);
        bossBars = new BossBarManager(this);

        getServer().getPluginManager().registerEvents(locks, this);
        getServer().getPluginManager().registerEvents(new MenuListener(), this);

        DimensionsCommand command = new DimensionsCommand(this);
        PluginCommand dimensionsCommand = getCommand("dimensions");
        dimensionsCommand.setExecutor(command);
        dimensionsCommand.setTabCompleter(command);

        // Every second: run out timers, count down the bossbars and open menus
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            dimensions.tick();
            bossBars.update();
            MenuListener.refreshOpenMenus();
        }, 20L, 20L);

        // Every minute: save where players came from
        Bukkit.getScheduler().runTaskTimer(this, returns::saveIfDirty, 1200L, 1200L);

        // Covers /reload: show bars and send anyone out of locked dimensions
        bossBars.refreshViewers();
        Bukkit.getScheduler().runTask(this, locks::evacuateAll);
    }

    @Override
    public void onDisable() {
        if (bossBars != null) bossBars.hideAll();
        if (returns != null) returns.save();
    }

    public ReturnLocations returns() {
        return returns;
    }

    public DimensionManager dimensions() {
        return dimensions;
    }

    public BossBarManager bossBars() {
        return bossBars;
    }

    public LockListener locks() {
        return locks;
    }
}
