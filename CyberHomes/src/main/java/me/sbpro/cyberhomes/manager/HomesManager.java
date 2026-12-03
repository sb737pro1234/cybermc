package me.sbpro.cyberhomes.manager;

import me.sbpro.cyberhomes.CyberHomes;
import me.sbpro.cyberhomes.model.Home;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Every player's homes (numbers 1-7), kept in memory and written to homes/data/homes.yml
 * as homes.&lt;uuid&gt;.Home&lt;n&gt;.{name, world, x, y, z, yaw, pitch} after every change.
 */
public class HomesManager {

    public static final int MAX_HOMES = 7;
    private static final List<String> ALLOWED_WORLDS = List.of("world", "world_nether", "world_the_end");

    private final CyberHomes plugin;
    private final File homesFile;
    private final YamlConfiguration homesConfig;
    private final Map<UUID, Map<Integer, Home>> homes = new HashMap<>();
    /** Raw saved data of homes whose world isn't loaded, by player and home number. */
    private final Map<UUID, Map<Integer, Map<String, Object>>> unloadedHomes = new HashMap<>();

    public HomesManager(CyberHomes plugin) {
        this.plugin = plugin;

        File folder = new File(plugin.getDataFolder(), "homes/data");
        folder.mkdirs();

        homesFile = new File(folder, "homes.yml");
        if (!homesFile.exists()) {
            try {
                homesFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().log(Level.SEVERE, "Could not create homes.yml", e);
            }
        }

        homesConfig = YamlConfiguration.loadConfiguration(homesFile);
        loadHomes();
    }

    // ==========================================
    // Loading / saving
    // ==========================================

    private static String path(String uuid, int number) {
        return "homes." + uuid + ".Home" + number;
    }

    /**
     * Rebuilds the in-memory homes from the loaded yml. Homes in worlds that aren't loaded can't be
     * used, but their saved data is kept so the next save writes them back instead of deleting them.
     */
    public void loadHomes() {
        homes.clear();
        unloadedHomes.clear();

        ConfigurationSection section = homesConfig.getConfigurationSection("homes");
        if (section == null) {
            return;
        }

        for (String uuidString : section.getKeys(false)) {
            UUID uuid = UUID.fromString(uuidString);
            Map<Integer, Home> playerHomes = new HashMap<>();

            for (int number = 1; number <= MAX_HOMES; number++) {
                String path = path(uuidString, number);
                if (!homesConfig.contains(path)) {
                    continue;
                }

                World world = Bukkit.getWorld(homesConfig.getString(path + ".world"));
                if (world == null) {
                    unloadedHomes.computeIfAbsent(uuid, k -> new HashMap<>())
                            .put(number, homesConfig.getConfigurationSection(path).getValues(false));
                    continue;
                }

                Location location = new Location(
                        world,
                        homesConfig.getDouble(path + ".x"),
                        homesConfig.getDouble(path + ".y"),
                        homesConfig.getDouble(path + ".z"),
                        (float) homesConfig.getDouble(path + ".yaw"),
                        (float) homesConfig.getDouble(path + ".pitch"));

                String name = homesConfig.getString(path + ".name", "Home " + number);
                playerHomes.put(number, new Home(location, name));
            }

            homes.put(uuid, playerHomes);
        }
    }

    /** Writes every home back to homes.yml (the whole homes section is replaced). */
    public void saveHomes() {
        homesConfig.set("homes", null);

        homes.forEach((uuid, playerHomes) -> playerHomes.forEach((number, home) -> {
            String path = path(uuid.toString(), number);
            Location location = home.getLocation();

            homesConfig.set(path + ".name", home.getName());
            homesConfig.set(path + ".world", location.getWorld().getName());
            homesConfig.set(path + ".x", location.getX());
            homesConfig.set(path + ".y", location.getY());
            homesConfig.set(path + ".z", location.getZ());
            homesConfig.set(path + ".yaw", location.getYaw());
            homesConfig.set(path + ".pitch", location.getPitch());
        }));

        // Homes in worlds that weren't loaded, unless that slot has since been reused.
        unloadedHomes.forEach((uuid, playerHomes) -> playerHomes.forEach((number, values) -> {
            if (!hasHome(uuid, number)) {
                values.forEach((key, value) -> homesConfig.set(path(uuid.toString(), number) + "." + key, value));
            }
        }));

        try {
            homesConfig.save(homesFile);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not save homes.yml", e);
        }
    }

    public void reloadHomes() {
        try {
            homesConfig.load(homesFile);
            loadHomes();
        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE, "Could not reload homes.yml", e);
        }
    }

    // ==========================================
    // Changes (each saves straight away)
    // ==========================================

    /** Sets (or moves) a home, keeping its name if it already existed. */
    public void setHome(UUID uuid, int number, Location location) {
        Home existing = getHome(uuid, number);
        String name = existing != null ? existing.getName() : "Home " + number;

        homes.computeIfAbsent(uuid, k -> new HashMap<>()).put(number, new Home(location, name));
        saveHomes();
    }

    public void deleteHome(UUID uuid, int number) {
        Map<Integer, Home> playerHomes = homes.get(uuid);
        if (playerHomes == null) {
            return;
        }

        playerHomes.remove(number);
        if (playerHomes.isEmpty()) {
            homes.remove(uuid);
        }
        saveHomes();
    }

    public void renameHome(UUID uuid, int number, String newName) {
        Home home = getHome(uuid, number);
        if (home == null) {
            return;
        }
        home.setName(newName.trim());
        saveHomes();
    }

    // ==========================================
    // Lookups
    // ==========================================

    public boolean hasHome(UUID uuid, int number) {
        return getHome(uuid, number) != null;
    }

    public Home getHome(UUID uuid, int number) {
        Map<Integer, Home> playerHomes = homes.get(uuid);
        return playerHomes == null ? null : playerHomes.get(number);
    }

    /** The player's homes by number (an empty, unsaved map if they have none). */
    public Map<Integer, Home> getHomes(UUID uuid) {
        return homes.getOrDefault(uuid, new HashMap<>());
    }

    public Home getHomeByName(UUID uuid, String name) {
        int number = getHomeNumber(uuid, name);
        return number == -1 ? null : getHome(uuid, number);
    }

    /** The number of the home with this name (ignoring case), or -1. */
    public int getHomeNumber(UUID uuid, String name) {
        Map<Integer, Home> playerHomes = homes.get(uuid);
        if (playerHomes == null) {
            return -1;
        }
        for (Map.Entry<Integer, Home> entry : playerHomes.entrySet()) {
            String homeName = entry.getValue().getName();
            if (homeName != null && homeName.equalsIgnoreCase(name)) {
                return entry.getKey();
            }
        }
        return -1;
    }

    /** The lowest free home number up to maxHomes, or -1. */
    public int getNextAvailableHome(UUID uuid, int maxHomes) {
        for (int number = 1; number <= maxHomes; number++) {
            if (!hasHome(uuid, number)) {
                return number;
            }
        }
        return -1;
    }

    /** Homes can only be set in the main survival worlds. */
    public static boolean isAllowedWorld(World world) {
        return world != null && ALLOWED_WORLDS.contains(world.getName());
    }

    /** Max homes of an online player (0 when offline). */
    public int getMaxHomes(UUID uuid) {
        Player player = Bukkit.getPlayer(uuid);
        return player == null ? 0 : getMaxHomes(player);
    }

    /** Highest cyber.homes.&lt;1-7&gt; permission the player has, or 0. */
    public int getMaxHomes(Player player) {
        for (int i = MAX_HOMES; i >= 1; i--) {
            if (player.hasPermission("cyber.homes." + i)) {
                return i;
            }
        }
        return 0;
    }
}
