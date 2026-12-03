package me.sbpro.cybercombat.manager;

import me.sbpro.cybercombat.Messages;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class CombatManager {

    private static final int COMBAT_TIME = 15;

    private final JavaPlugin plugin;
    private final Map<UUID, Integer> combatTimers = new HashMap<>();
    private final Set<UUID> combatLoggedOut = new HashSet<>();

    private BukkitTask timerTask;
    // Set once the server starts restarting/stopping; nobody can be tagged after that.
    private boolean restarting;

    public CombatManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void tag(Player player, Player opponent) {

        if (restarting) {
            return;
        }

        boolean wasInCombat = isInCombat(player);

        combatTimers.put(player.getUniqueId(), COMBAT_TIME);
        updateActionBar(player);

        // Only announce entering combat the first time they're tagged,
        // not on every subsequent hit that just refreshes the timer.
        if (!wasInCombat) {
            sendEnteredCombatMessage(player, opponent);
        }
    }

    public boolean isInCombat(Player player) {
        return combatTimers.containsKey(player.getUniqueId());
    }

    public int getRemainingTime(Player player) {
        return combatTimers.getOrDefault(player.getUniqueId(), 0);
    }

    public void remove(Player player) {

        boolean wasInCombat = combatTimers.remove(player.getUniqueId()) != null;

        player.sendActionBar(Component.empty());

        if (wasInCombat) {
            sendLeftCombatMessage(player);
        }
    }

    /**
     * Takes everyone out of combat without a message (used when the server restarts/stops).
     */
    public void clearAll() {
        restarting = true;
        for (UUID uuid : combatTimers.keySet()) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                player.sendActionBar(Component.empty());
            }
        }
        combatTimers.clear();
    }

    public boolean isRestarting() {
        return restarting;
    }

    /**
     * Marks a player as having combat logged.
     */
    public void markCombatLoggedOut(Player player) {
        combatLoggedOut.add(player.getUniqueId());
    }

    /**
     * Checks whether a player combat logged.
     */
    public boolean wasCombatLoggedOut(Player player) {
        return combatLoggedOut.contains(player.getUniqueId());
    }

    /**
     * Removes the combat logout status.
     */
    public void clearCombatLoggedOut(Player player) {
        combatLoggedOut.remove(player.getUniqueId());
    }

    public void startTimer() {
        timerTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L);
    }

    /** Every second: count each tag down; untag (with a message) at 0, drop offline players silently. */
    private void tick() {
        Iterator<Map.Entry<UUID, Integer>> it = combatTimers.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Integer> entry = it.next();
            Player player = Bukkit.getPlayer(entry.getKey());
            if (player == null) {
                it.remove();
                continue;
            }

            int time = entry.getValue() - 1;
            if (time <= 0) {
                it.remove();
                player.sendActionBar(Component.empty());
                sendLeftCombatMessage(player);
                continue;
            }

            entry.setValue(time);
            updateActionBar(player);
        }
    }

    public void stopTimer() {
        if (timerTask != null) {
            timerTask.cancel();
            timerTask = null;
        }
    }

    private void updateActionBar(Player player) {
        player.sendActionBar(Messages.combatActionBar(getRemainingTime(player)));
    }

    private void sendEnteredCombatMessage(Player player, Player opponent) {
        player.sendMessage(Messages.enteredCombat(opponent.getName(), COMBAT_TIME));
    }

    private void sendLeftCombatMessage(Player player) {
        player.sendMessage(Messages.LEFT_COMBAT);
    }
}