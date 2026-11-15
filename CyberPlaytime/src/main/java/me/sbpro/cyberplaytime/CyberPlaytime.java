package me.sbpro.cyberplaytime;

import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import me.sbpro.cyberplaytime.commands.playtop.PlayTimeCommand;
import me.sbpro.cyberplaytime.commands.playtop.PlayTopCommand;
import me.sbpro.cyberplaytime.commands.playtop.PlayTopListener;
import me.sbpro.cyberplaytime.placeholder.PlaytimePlaceholderExpansion;
import me.sbpro.cyberplaytime.rewards.ClaimManager;
import me.sbpro.cyberplaytime.rewards.RewardClaimer;
import me.sbpro.cyberplaytime.rewards.RewardNotifier;
import me.sbpro.cyberplaytime.rewards.RewardsCommand;
import me.sbpro.cyberplaytime.rewards.RewardsMenuHolder;
import me.sbpro.cyberplaytime.rewards.RewardsMenuListener;

public final class CyberPlaytime extends JavaPlugin {

    private ClaimManager claims;
    private RewardClaimer claimer;
    private RewardNotifier notifier;

    @Override
    public void onEnable() {

        // Rewards
        claims = new ClaimManager(this);
        claimer = new RewardClaimer(claims);
        notifier = new RewardNotifier(this, claimer);
        notifier.start();

        // Commands
        getCommand("playtop").setExecutor(new PlayTopCommand(this));

        RewardsCommand rewardsCommand = new RewardsCommand(this);
        getCommand("playtimerewards").setExecutor(rewardsCommand);
        getCommand("playtimerewards").setTabCompleter(rewardsCommand);

        PlayTimeCommand playTimeCommand = new PlayTimeCommand(rewardsCommand);
        getCommand("playtime").setExecutor(playTimeCommand);
        getCommand("playtime").setTabCompleter(playTimeCommand);

        // Listeners
        getServer().getPluginManager().registerEvents(new PlayTopListener(), this);
        getServer().getPluginManager().registerEvents(new RewardsMenuListener(claimer), this);
        getServer().getPluginManager().registerEvents(notifier, this);

        // PlaceholderAPI
        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            new PlaytimePlaceholderExpansion(this).register();
            getLogger().info("PlaceholderAPI expansion registered: %cyberplaytime%.");
        }
    }

    @Override
    public void onDisable() {
        // Close open rewards menus so nothing can be clicked while the plugin is gone
        for (Player player : getServer().getOnlinePlayers()) {
            if (player.getOpenInventory().getTopInventory().getHolder(false) instanceof RewardsMenuHolder) {
                player.closeInventory();
            }
        }
    }

    public void openRewards(Player player) {
        player.openInventory(new RewardsMenuHolder(claimer, claims, player).getInventory());
    }

    public ClaimManager claims() {
        return claims;
    }

    public RewardNotifier notifier() {
        return notifier;
    }
}
