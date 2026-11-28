package me.sbpro.cyberserverutils.maintenance;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.logging.Level;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import me.sbpro.cyberserverutils.CyberServerUtils;
import me.sbpro.cyberserverutils.Messages;

/**
 * Cyber's own whitelist: while maintenance is on, only staff (cyber.maintenance.bypass) and added players
 * can join. Saved to maintenance.yml, so it stays on across restarts.
 */
public final class MaintenanceManager {

    public static final String BYPASS_PERMISSION = "cyber.maintenance.bypass";

    private final CyberServerUtils plugin;
    private final File file;

    private boolean enabled;
    // uuid -> last known name
    private final Map<UUID, String> players = new TreeMap<>();

    public MaintenanceManager(CyberServerUtils plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "maintenance.yml");
    }

    public void load() {
        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        enabled = config.getBoolean("enabled", false);
        players.clear();

        // Hand-written list of names (players: [Name1, Name2]); placeholder UUIDs until they join
        for (String name : config.getStringList("players")) {
            players.put(UUID.nameUUIDFromBytes(("maintenance:" + name.toLowerCase()).getBytes(StandardCharsets.UTF_8)), name);
        }

        ConfigurationSection section = config.getConfigurationSection("players");
        if (section != null) {
            for (String key : section.getKeys(false)) {
                try {
                    players.put(UUID.fromString(key), section.getString(key, key));
                } catch (IllegalArgumentException e) {
                    plugin.getLogger().warning("Skipped an invalid UUID in maintenance.yml: " + key);
                }
            }
        }
    }

    private void save() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("enabled", enabled);
        for (Map.Entry<UUID, String> entry : players.entrySet()) {
            config.set("players." + entry.getKey(), entry.getValue());
        }
        try {
            config.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not save maintenance.yml", e);
        }
    }

    public boolean enabled() {
        return enabled;
    }

    /** Turns maintenance on or off. Turning it on kicks everyone who isn't allowed. Returns how many were kicked. */
    public int setEnabled(boolean enabled) {
        this.enabled = enabled;
        save();
        if (!enabled) {
            return 0;
        }
        int kicked = 0;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!allowed(player.getUniqueId(), player.getName(), player.hasPermission(BYPASS_PERMISSION))) {
                player.kick(Messages.MAINTENANCE_KICK);
                kicked++;
            }
        }
        return kicked;
    }

    /**
     * Allowed when maintenance is off, they have the bypass permission, OR they're in maintenance.yml
     * (by UUID, or by name for entries added to the file by hand - the UUID is filled in when they join).
     */
    public boolean allowed(UUID uuid, String name, boolean bypass) {
        if (!enabled || bypass || players.containsKey(uuid)) {
            return true;
        }
        UUID handAdded = null;
        for (Map.Entry<UUID, String> entry : players.entrySet()) {
            if (entry.getValue().equalsIgnoreCase(name)) {
                handAdded = entry.getKey();
                break;
            }
        }
        if (handAdded == null) {
            return false;
        }
        players.remove(handAdded);
        players.put(uuid, name);
        save();
        return true;
    }

    /** False if they were already added (the stored name is still updated). */
    public boolean add(UUID uuid, String name) {
        boolean added = players.put(uuid, name) == null;
        save();
        return added;
    }

    /** Removes by name (case-insensitive). Returns the removed player's name, or null. Kicks them if maintenance is on. */
    public String remove(String name) {
        for (Map.Entry<UUID, String> entry : players.entrySet()) {
            if (entry.getValue().equalsIgnoreCase(name)) {
                UUID uuid = entry.getKey();
                String removed = entry.getValue();
                players.remove(uuid);
                save();
                Player online = Bukkit.getPlayer(uuid);
                if (online != null && !allowed(uuid, online.getName(), online.hasPermission(BYPASS_PERMISSION))) {
                    online.kick(Messages.MAINTENANCE_KICK);
                }
                return removed;
            }
        }
        return null;
    }

    public Map<UUID, String> players() {
        return players;
    }
}
