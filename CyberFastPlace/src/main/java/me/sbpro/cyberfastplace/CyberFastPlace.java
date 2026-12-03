package me.sbpro.cyberfastplace;

import me.sbpro.cyberfastplace.commands.FPCommand;
import me.sbpro.cyberfastplace.listeners.FastPlaceListener;
import me.sbpro.cyberfastplace.manager.FastPlaceManager;
import org.bukkit.plugin.java.JavaPlugin;

/** /fp: place a line of blocks (or crops/saplings) with one click. */
public final class CyberFastPlace extends JavaPlugin {

    private FastPlaceManager fastPlaceManager;
    private boolean debugMode;

    @Override
    public void onEnable() {
        getLogger().info("CyberFastPlace enabled!");
        saveDefaultConfig();
        debugMode = getConfig().getBoolean("debug", false);

        fastPlaceManager = new FastPlaceManager();
        getCommand("fp").setExecutor(new FPCommand(fastPlaceManager));
        getServer().getPluginManager().registerEvents(new FastPlaceListener(fastPlaceManager, this), this);

        if (debugMode) {
            getLogger().info("Debug mode enabled!");
        }
    }

    @Override
    public void onDisable() {
        getLogger().info("CyberFastPlace disabled!");
    }

    public FastPlaceManager getFastPlaceManager() {
        return fastPlaceManager;
    }

    public boolean isDebugMode() {
        return debugMode;
    }

    /** Logs only when debug: true in config.yml. */
    public void debug(String message) {
        if (debugMode) {
            getLogger().info(message);
        }
    }
}
