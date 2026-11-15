package me.sbpro.cyberplaytime.rewards;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;

import me.sbpro.cyberplaytime.Messages;
import me.sbpro.cyberplaytime.Rewards;

/**
 * Tells players about rewards they can claim: a summary shortly after joining,
 * then a message each time a new milestone unlocks while they're online.
 */
public final class RewardNotifier implements Listener {

    private final Plugin plugin;
    private final RewardClaimer claimer;

    /** Milestones each online player has already been told about this session. */
    private final Map<UUID, Set<String>> notified = new HashMap<>();

    public RewardNotifier(Plugin plugin, RewardClaimer claimer) {
        this.plugin = plugin;
        this.claimer = claimer;
    }

    public void start() {
        Bukkit.getScheduler().runTaskTimer(plugin, this::check, Rewards.CHECK_INTERVAL, Rewards.CHECK_INTERVAL);
    }

    /** Clears what the player has been told, e.g. after an admin reset, so they get told again. */
    public void forget(UUID player) {
        notified.remove(player);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        // Delayed so it isn't lost among the other join messages
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) return;

            List<Milestone> claimable = claimer.claimable(player);
            Set<String> told = notified.computeIfAbsent(player.getUniqueId(), uuid -> new HashSet<>());
            claimable.forEach(milestone -> told.add(milestone.id()));

            if (!claimable.isEmpty()) {
                player.sendMessage(Messages.rewardsWaiting(claimable.size()));
                player.playSound(Messages.SOUND_AVAILABLE);
            }
        }, 60L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        notified.remove(event.getPlayer().getUniqueId());
    }

    private void check() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            // Keep progress bars in an open rewards menu up to date
            if (player.getOpenInventory().getTopInventory().getHolder(false) instanceof RewardsMenuHolder menu) {
                menu.render();
            }

            Set<String> told = notified.computeIfAbsent(player.getUniqueId(), uuid -> new HashSet<>());
            for (Milestone milestone : claimer.claimable(player)) {
                if (told.add(milestone.id())) {
                    player.sendMessage(Messages.milestoneUnlocked(milestone));
                    player.sendActionBar(Messages.milestoneUnlockedActionBar(milestone));
                    player.playSound(Messages.SOUND_AVAILABLE);
                }
            }
        }
    }
}
