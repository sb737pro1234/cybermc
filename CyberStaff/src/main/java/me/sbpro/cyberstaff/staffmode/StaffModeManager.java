package me.sbpro.cyberstaff.staffmode;

import me.sbpro.cyberstaff.CyberStaff;
import me.sbpro.cyberstaff.Messages;
import me.sbpro.cyberstaff.vanish.VanishManager;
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
 * Staff mode (/staffmode, /sfmode, /staff mode).
 *
 * Entering: your inventory, location, game mode, flight and vanish state are saved to staffmode/<uuid>.yml,
 * your inventory is cleared, you're vanished (you can unvanish), you can fly and can't
 * be hurt. A "STAFF MODE" boss bar shows.
 *
 * The file IS staff mode: leaving the server, a restart or a crash keeps you in staff mode, and it
 * carries on when you join again. Only /staffmode again takes you out: the staff mode inventory is thrown
 * away and everything saved is put back.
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

    private VanishManager vanish;

    public StaffModeManager(CyberStaff plugin) {
        this.plugin = plugin;
        this.folder = new File(plugin.getDataFolder(), "staffmode");
    }

    /** Set once vanish has started (vanish is created later in onEnable). */
    public void setVanish(VanishManager vanish) {
        this.vanish = vanish;
    }

    public boolean isActive(Player player) {
        return active.contains(player.getUniqueId());
    }

    /** In staff mode, or will be when they next join (they left while in it). */
    public boolean hasSavedState(UUID uuid) {
        return file(uuid).exists();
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
            disable(player);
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
            // Already saved (shouldn't happen - joining resumes it): just carry on.
            resume(player, false);
            return;
        }

        YamlConfiguration data = new YamlConfiguration();
        data.set("inventory", Base64.getEncoder().encodeToString(
                ItemStack.serializeItemsAsBytes(player.getInventory().getContents())));
        data.set("location", player.getLocation());
        data.set("gamemode", player.getGameMode().name());
        data.set("allow-flight", player.getAllowFlight());
        data.set("flying", player.isFlying());
        data.set("was-vanished", vanish != null && vanish.isVanished(player));
        data.set("health", player.getHealth());
        data.set("food", player.getFoodLevel());
        data.set("saturation", (double) player.getSaturation());
        data.set("exhaustion", (double) player.getExhaustion());
        data.set("level", player.getLevel());
        data.set("exp", (double) player.getExp());
        data.set("total-exp", player.getTotalExperience());

        try {
            folder.mkdirs();
            data.save(file);
        } catch (IOException exception) {
            plugin.getLogger().log(Level.SEVERE, "Could not save " + player.getName() + "'s inventory for staff mode", exception);
            player.sendMessage(Messages.STAFF_MODE_SAVE_FAILED);
            return;
        }

        player.closeInventory();
        player.getInventory().clear();
        player.setItemOnCursor(null);
        player.setFireTicks(0);
        player.setFallDistance(0);

        activate(player, true);
        player.sendMessage(Messages.STAFF_MODE_ENABLED);
    }

    /**
     * Back in staff mode after joining (or a /reload) with a saved file. Their staff mode inventory
     * is whatever they had when they left; the real one is still in the file.
     */
    public void resume(Player player, boolean tell) {
        if (isActive(player) || !file(player.getUniqueId()).exists()) {
            return;
        }
        activate(player, false);
        if (tell) {
            player.sendMessage(Messages.STAFF_MODE_RESUMED);
        }
    }

    /** Flight, boss bar, metadata, and vanish (turned on, but they can unvanish). */
    private void activate(Player player, boolean announceVanish) {
        active.add(player.getUniqueId());
        player.setMetadata(METADATA_KEY, new FixedMetadataValue(plugin, true));
        player.setAllowFlight(true);
        player.setFlying(true);
        player.showBossBar(bossBar);

        if (vanish != null && !vanish.isVanished(player)) {
            vanish.vanish(player, announceVanish);
        }
    }

    // ================================================================
    //                              LEAVE
    // ================================================================

    public void disable(Player player) {
        if (!active.remove(player.getUniqueId())) {
            return;
        }
        player.removeMetadata(METADATA_KEY, plugin);
        player.hideBossBar(bossBar);

        boolean wasVanished = false;
        File file = file(player.getUniqueId());
        if (file.exists()) {
            wasVanished = YamlConfiguration.loadConfiguration(file).getBoolean("was-vanished", false);
            restore(player, file);
        }

        // Only stay vanished if they were before staff mode.
        if (vanish != null && !wasVanished) {
            vanish.unvanish(player);
        }
        player.sendMessage(Messages.STAFF_MODE_DISABLED);
    }

    /** Leaving the server: they stay in staff mode (file kept), this server just stops tracking them. */
    public void handleQuit(Player player) {
        if (active.remove(player.getUniqueId())) {
            player.removeMetadata(METADATA_KEY, plugin);
            player.hideBossBar(bossBar);
        }
    }

    /** Server stopping / reloading: everyone stays in staff mode (files kept) and resumes when they join. */
    public void shutdown() {
        for (UUID uuid : new ArrayList<>(active)) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                player.removeMetadata(METADATA_KEY, plugin);
                player.hideBossBar(bossBar);
            }
        }
        active.clear();
    }

    /** Throws away the staff mode inventory, puts the saved one back, then deletes the file. */
    private void restore(Player player, File file) {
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
        // Health, hunger and XP as they were before staff mode (older files don't have them).
        if (data.contains("health")) {
            double max = player.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH) != null
                    ? player.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).getValue()
                    : 20.0;
            player.setHealth(Math.max(0.5, Math.min(max, data.getDouble("health"))));
            player.setFoodLevel(data.getInt("food", 20));
            player.setSaturation((float) data.getDouble("saturation", 5.0));
            player.setExhaustion((float) data.getDouble("exhaustion", 0.0));
            player.setLevel(data.getInt("level", 0));
            player.setExp((float) data.getDouble("exp", 0.0));
            player.setTotalExperience(data.getInt("total-exp", 0));
        }

        player.setAllowFlight(data.getBoolean("allow-flight", false));
        player.setFlying(player.getAllowFlight() && data.getBoolean("flying", false));
        player.setFallDistance(0);

        Location location = data.getLocation("location");
        if (location != null && location.getWorld() != null) {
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
