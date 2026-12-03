package me.sbpro.cybersupertools;

import me.sbpro.cybersupertools.commands.SuperToolsCommand;
import me.sbpro.cybersupertools.listeners.SuperToolListener;
import me.sbpro.cybersupertools.tools.SuperToolManager;
import org.bukkit.plugin.java.JavaPlugin;

public final class CyberSuperTools extends JavaPlugin {

    @Override
    public void onEnable() {
        SuperToolManager toolManager = new SuperToolManager(this);

        SuperToolsCommand command = new SuperToolsCommand(toolManager);
        getCommand("supertools").setExecutor(command);
        getCommand("supertools").setTabCompleter(command);

        getServer().getPluginManager().registerEvents(new SuperToolListener(this, toolManager), this);

        getLogger().info("CyberSuperTools enabled.");
    }

    @Override
    public void onDisable() {
        getLogger().info("CyberSuperTools disabled.");
    }
}
