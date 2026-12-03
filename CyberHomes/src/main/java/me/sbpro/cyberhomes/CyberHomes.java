package me.sbpro.cyberhomes;

import me.sbpro.cyberhomes.delhome.DelHomeCommand;
import me.sbpro.cyberhomes.delhome.DelHomeTabCompleter;
import me.sbpro.cyberhomes.homes.HomeTabCompleter;
import me.sbpro.cyberhomes.homes.HomesCommand;
import me.sbpro.cyberhomes.listener.HomesListener;
import me.sbpro.cyberhomes.manager.HomesManager;
import me.sbpro.cyberhomes.sethome.SetHomeCommand;
import me.sbpro.cyberhomes.sethome.SetHomeTabCompleter;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.plugin.java.JavaPlugin;

public final class CyberHomes extends JavaPlugin {

    private HomesManager homesManager;

    public HomesManager getHomesManager() {
        return homesManager;
    }

    @Override
    public void onEnable() {
        getConfig().options().copyDefaults();
        saveDefaultConfig();

        getLogger().info("Cyber Homes » Enabled.");

        // Loads homes.yml straight away.
        homesManager = new HomesManager(this);

        // /homes (alias /home in plugin.yml), /sethome, /delhome
        register("homes", new HomesCommand(this), new HomeTabCompleter(this));
        register("sethome", new SetHomeCommand(this), new SetHomeTabCompleter());
        register("delhome", new DelHomeCommand(this), new DelHomeTabCompleter(this));

        getServer().getPluginManager().registerEvents(new HomesListener(this), this);

        getLogger().info("Cyber Homes » Loaded successfully.");
    }

    private void register(String name, CommandExecutor executor, TabCompleter completer) {
        PluginCommand command = getCommand(name);
        if (command != null) {
            command.setExecutor(executor);
            command.setTabCompleter(completer);
        }
    }

    @Override
    public void onDisable() {
        if (homesManager != null) {
            homesManager.saveHomes();
        }
        getLogger().info("Cyber Homes » Disabled.");
    }
}
