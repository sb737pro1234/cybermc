package me.sbpro.cyberstaff.staffmode;

import me.sbpro.cyberstaff.CyberStaff;
import me.sbpro.cyberstaff.Messages;
import net.kyori.adventure.bossbar.BossBar;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.metadata.FixedMetadataValue;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Staff mode (/staffmode, /sfmode, /mod, /moderate).
 *
 * Entering: your inventory, location, game mode and flight are saved to staffmode/<uuid>.yml,
 * your inventory is cleared, and you can fly and can't be hurt. A "STAFF MODE" boss bar shows.
 * Leaving (or quitting): the staff mode inventory is thrown away, and everything saved is put back.
 * If the server crashes, the saved file is restored the next time you join.
 *
 * Needed for: /offend, /offence new|change|remove|reset, /invsee, other players' ender chests, /freeze(all).
 */
public final class StaffModeManager {

    public static final String PERMISSION = "cyber.staff.staffmode";

    /** Player metadata set while in staff mode, so other plugins can check it without depending on CyberStaff. */
    public static final String METADATA_KEY = "staffmode";

    private final CyberStaff plugin;
    private final File folder;
    private final Set<UUID> active = new HashSet<>();
    private final BossBar bossBar = BossBar.bossBar(Messages.STAFF_MODE_BOSSBAR, 1f, BossBar.Color.BLUE, BossBar.Overlay.PROGRESS);

    public StaffModeManager(CyberStaff plugin) {
        this.plugin = plugin;
        this.folder = new File(plugin.getDataFolder(), "staffmode");
    }

    public boolean isActive(Player player) {
        return active.contains(player.getUniqueId());
    }

    /**
     * For commands that need staff mode. Console always passes.
     * @return true if the sender may continue; otherwise they are told to use /staffmode.
     */
    public boolean require(CommandSender sender) {
        if (!(sender instanceof Player player) || isActive(player)) {
            return true;
        }
        sender.sendMessage(Messages.STAFF_MODE_REQUIRED);
        return false;
    }

    public void toggle(Player player) {
        if (isActive(player)) {
            disable(player, true);
        } else {
            enable(player);
        }
    }

    // ================================================================
    //                              ENTER
    // ================================================================

    public void enable(Player player) {
        if (isActive(player)) {
            return;
        }

        File file = file(player.getUniqueId());
        if (file.exists()) {
            // Left over from a crash: give the real inventory back first.
            restore(player, file, true);
        }

        YamlConfiguration data = new YamlConfiguration();
        data.set("inventory", Base64.getEncoder().encodeToString(
                ItemStack.serializeItemsAsBytes(player.getInventory().getContents())));
        data.set("location", player.getLocation());
        data.set("gamemode", player.getGameMode().name());
        data.set("allow-flight", player.getAllowFlight());
        data.set("flying", player.isFlying());

        try {
            folder.mkdirs();
            data.save(file);
        } catch (IOException exception) {
            plugin.getLogger().log(Level.SEVERE, "Could not save " + player.getName() + "'s inventory for staff mode", exception);
            player.sendMessage(Messages.STAFF_MODE_SAVE_FAILED);
            return;
        }

        active.add(player.getUniqueId());
        player.setMetadata(METADATA_KEY, new FixedMetadataValue(plugin, true));

        player.closeInventory();
        player.getInventory().clear();
        player.setItemOnCursor(null);
        player.setAllowFlight(true);
        player.setFlying(true);
        player.setFireTicks(0);
        player.setFallDistance(0);
        player.showBossBar(bossBar);
        player.sendMessage(Messages.STAFF_MODE_ENABLED);
    }

    // ================================================================
    //                              LEAVE
    // ================================================================

    /** @param message false when quitting/shutting down (nobody to tell). */
    public void disable(Player player, boolean message) {
        if (!active.remove(player.getUniqueId())) {
            return;
        }
        player.removeMetadata(METADATA_KEY, plugin);
        player.hideBossBar(bossBar);

        File file = file(player.getUniqueId());
        if (file.exists()) {
            restore(player, file, true);
        }
        if (message) {
            player.sendMessage(Messages.STAFF_MODE_DISABLED);
        }
    }

    /** Joined with a saved file but not in staff mode = the server stopped while they were in it. */
    public void recover(Player player) {
        File file = file(player.getUniqueId());
        if (!isActive(player) && file.exists()) {
            restore(player, file, true);
            player.sendMessage(Messages.STAFF_MODE_RECOVERED);
        }
    }

    public void shutdown() {
        for (UUID uuid : new ArrayList<>(active)) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                disable(player, false);
            }
        }
        active.clear();
    }

    /** Throws away the staff mode inventory, puts the saved one back, then deletes the file. */
    private void restore(Player player, File file, boolean teleport) {
        YamlConfiguration data = YamlConfiguration.loadConfiguration(file);

        player.closeInventory();
        player.setItemOnCursor(null);
        player.getInventory().clear();

        String inventory = data.getString("inventory");
        if (inventory != null) {
            try {
                player.getInventory().setContents(ItemStack.deserializeItemsFromBytes(Base64.getDecoder().decode(inventory)));
            } catch (RuntimeException exception) {
                // Keep the file so nothing is lost; an admin can look at it.
                plugin.getLogger().log(Level.SEVERE, "Could not restore " + player.getName()
                        + "'s inventory from " + file.getName() + " (file kept)", exception);
                player.sendMessage(Messages.STAFF_MODE_RESTORE_FAILED);
                return;
            }
        }

        GameMode gameMode = parseGameMode(data.getString("gamemode"));
        if (gameMode != null) {
            player.setGameMode(gameMode);
        }
        player.setAllowFlight(data.getBoolean("allow-flight", false));
        player.setFlying(player.getAllowFlight() && data.getBoolean("flying", false));
        player.setFallDistance(0);

        Location location = data.getLocation("location");
        if (teleport && location != null && location.getWorld() != null) {
            player.teleport(location);
        }

        if (!file.delete()) {
            plugin.getLogger().warning("Could not delete " + file.getPath());
        }
    }

    private static GameMode parseGameMode(String name) {
        if (name == null) {
            return null;
        }
        try {
            return GameMode.valueOf(name);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private File file(UUID uuid) {
        return new File(folder, uuid + ".yml");
    }

    public List<Player> activePlayers() {
        List<Player> players = new ArrayList<>();
        for (UUID uuid : active) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                players.add(player);
            }
        }
        return players;
    }
}
