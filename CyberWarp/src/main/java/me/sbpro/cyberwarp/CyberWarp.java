package me.sbpro.cyberwarp;

import me.sbpro.cyberwarp.commands.SetWarpCommand;
import me.sbpro.cyberwarp.commands.WarpCommand;
import me.sbpro.cyberwarp.warp.WarpHelper;
import net.kyori.adventure.text.Component;
import org.bukkit.plugin.java.JavaPlugin;

public final class CyberWarp extends JavaPlugin {

    private WarpHelper warpHelper;

    @Override
    public void onEnable() {
        getLogger().info("Cyber Warp » Plugin Starting.");

        saveDefaultConfig();
        warpHelper = new WarpHelper(this);

        registerWarp("spawn", "spawn", "setspawn", Messages.SPAWN_SET);
        registerWarp("warzone", "warzone", "setwarzone", Messages.WARZONE_SET);
        registerWarp("crates", "crates", "setcrates", Messages.CRATES_SET);

        getServer().getPluginManager().registerEvents(warpHelper, this);

        getLogger().info("Cyber Warp » Plugin Enabled.");
    }

    /** Wires a warp's teleport command and its admin set command (both in plugin.yml). */
    private void registerWarp(String warpName, String command, String setCommand, Component setMessage) {
        getCommand(command).setExecutor(new WarpCommand(warpHelper, warpName));
        getCommand(setCommand).setExecutor(new SetWarpCommand(warpHelper, warpName, setMessage));
    }

    @Override
    public void onDisable() {
        if (warpHelper != null) {
            warpHelper.shutdown();
        }
        getLogger().info("Cyber Warp » Plugin Disabled.");
    }

    public WarpHelper getWarpHelper() {
        return warpHelper;
    }
}
