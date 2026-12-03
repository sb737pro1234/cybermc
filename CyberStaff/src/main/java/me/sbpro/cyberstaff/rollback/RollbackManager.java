package me.sbpro.cyberstaff.rollback;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.concurrent.CompletableFuture;

/**
 * Inventory rollback (from InventoryRollbackPlus): takes backups on join, quit, death and world change,
 * and owns rollback.yml and the backup files.
 */
public final class RollbackManager implements Listener {

    private final RollbackConfig config;
    private final BackupStorage storage;

    public RollbackManager(JavaPlugin plugin) {
        this.config = new RollbackConfig(plugin);
        config.reload();
        this.storage = new BackupStorage(plugin, config);
    }

    public RollbackConfig config() {
        return config;
    }

    public BackupStorage storage() {
        return storage;
    }

    public void shutdown() {
        storage.shutdown();
    }

    /**
     * Saves a backup of the player now (main thread).
     * @return null if it was skipped (empty inventory and save-empty-inventories is off)
     */
    public CompletableFuture<Void> save(Player player, LogType type, String deathReason) {
        if (!config.saveEmptyInventories() && player.getInventory().isEmpty()) {
            return null;
        }
        return storage.save(Backup.of(player, type, deathReason));
    }

    // ================================================================
    //                           TRIGGERS
    // ================================================================

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        save(event.getPlayer(), LogType.JOIN, null);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        save(event.getPlayer(), LogType.QUIT, null);
    }

    /** Lowest, so it's saved before other plugins (graves, keep-inventory) change or clear the inventory. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onDeath(PlayerDeathEvent event) {
        Component message = event.deathMessage();
        String reason = message == null ? null : PlainTextComponentSerializer.plainText().serialize(message);
        save(event.getPlayer(), LogType.DEATH, reason);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorldChange(PlayerChangedWorldEvent event) {
        save(event.getPlayer(), LogType.WORLD_CHANGE, null);
    }
}
