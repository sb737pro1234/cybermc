package me.sbpro.cyberrewards;

import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import me.sbpro.cyberrewards.dailylogin.DailyLoginClaimer;
import me.sbpro.cyberrewards.dailylogin.DailyLoginCommand;
import me.sbpro.cyberrewards.dailylogin.DailyLoginListener;
import me.sbpro.cyberrewards.dailylogin.DailyLoginManager;
import me.sbpro.cyberrewards.dailylogin.DailyLoginMenuHolder;
import me.sbpro.cyberrewards.dailylogin.DailyRewardManager;

public final class CyberRewards extends JavaPlugin {

    private DailyRewardManager rewards;
    private DailyLoginManager login;
    private DailyLoginClaimer claimer;
    private DailyLoginListener dailyLoginListener;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        // Daily login
        rewards = new DailyRewardManager(this);
        login = new DailyLoginManager(this, rewards);
        login.clampDay();
        login.checkRollover();
        claimer = new DailyLoginClaimer(login, rewards);

        dailyLoginListener = new DailyLoginListener(this, claimer, login, rewards);
        dailyLoginListener.start();

        // Commands
        DailyLoginCommand dailyLoginCommand = new DailyLoginCommand(this);
        getCommand("dailylogin").setExecutor(dailyLoginCommand);
        getCommand("dailylogin").setTabCompleter(dailyLoginCommand);

        // Listeners
        getServer().getPluginManager().registerEvents(dailyLoginListener, this);
    }

    @Override
    public void onDisable() {
        // Close open calendars so nothing can be clicked while the plugin is gone
        for (Player player : getServer().getOnlinePlayers()) {
            if (player.getOpenInventory().getTopInventory().getHolder(false) instanceof DailyLoginMenuHolder) {
                player.closeInventory();
            }
        }
    }

    /** Reloads config.yml and rewards.yml (the calendar's state in dailylogin.yml is kept). */
    public void reload() {
        reloadConfig();
        login.loadZone();
        rewards.load();
        login.clampDay();
        dailyLoginListener.checkRollover();
        refreshMenus();
    }

    public void openDailyLogin(Player player) {
        dailyLoginListener.checkRollover();
        player.openInventory(new DailyLoginMenuHolder(claimer, login, rewards, player).getInventory());
    }

    /** Redraws every open calendar. */
    public void refreshMenus() {
        for (Player player : getServer().getOnlinePlayers()) {
            if (player.getOpenInventory().getTopInventory().getHolder(false) instanceof DailyLoginMenuHolder menu) {
                menu.render();
            }
        }
    }

    public DailyRewardManager rewards() {
        return rewards;
    }

    public DailyLoginManager login() {
        return login;
    }
}
