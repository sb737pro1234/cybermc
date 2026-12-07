package me.sbpro.cyberhub.launchpad;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Input;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

/**
 * Loads/saves launchpads.yml and runs launches.
 *
 * A launch is two scripted phases driven by setting the player's velocity every tick
 * (client-predicted, so it looks smooth):
 *   1. pad → peak, fast at first and easing to a stop at the top
 *   2. peak → landing, a slow glide that eases in and out
 * The player's own WASD push is cancelled out each tick, so they can only look around.
 */
public final class LaunchpadManager {

    /** Set on players mid-launch so other listeners (Ender Bow) can skip them. */
    public static final String LAUNCHING_METADATA = "cyberhub_launching";

    // Ascent: average blocks per tick (sine ease-out, so it starts ~1.4 b/t and stops at the peak)
    private static final double ASCENT_SPEED = 0.9;

    // Descent: average horizontal / vertical blocks per tick (smoothstep, starts and ends at rest)
    private static final double GLIDE_HORIZONTAL_SPEED = 0.45;
    private static final double GLIDE_VERTICAL_SPEED = 0.3;

    /** Ticks after landing before the same player can be launched again. */
    private static final int RELAUNCH_COOLDOWN_TICKS = 30;

    /** Ticks after landing that fall damage is still ignored. */
    private static final int FALL_PROTECTION_TICKS = 40;

    private final JavaPlugin plugin;
    private final File file;

    private final Map<String, Launchpad> pads = new LinkedHashMap<>();

    /** world name → block → pad, rebuilt whenever pads change. */
    private final Map<String, Map<Launchpad.BlockPos, Launchpad>> byBlock = new HashMap<>();

    private final Map<UUID, ActiveLaunch> active = new HashMap<>();
    private final Map<UUID, Integer> cooldownUntil = new HashMap<>();
    private final Map<UUID, Integer> fallProtectedUntil = new HashMap<>();

    private record ActiveLaunch(BukkitTask task, boolean hadAllowFlight) {}

    public LaunchpadManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "launchpads.yml");
        load();
    }

    // ------------------------------------------------------------------ Storage

    private void load() {
        pads.clear();
        if (!file.exists()) {
            rebuildIndex();
            return;
        }

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = yaml.getConfigurationSection("launchpads");
        if (root != null) {
            for (String name : root.getKeys(false)) {
                ConfigurationSection section = root.getConfigurationSection(name);
                if (section == null) continue;

                String world = section.getString("world");
                if (world == null) {
                    plugin.getLogger().warning("Launchpad '" + name + "' has no world, skipping.");
                    continue;
                }

                Launchpad pad = new Launchpad(name, world);
                for (String text : section.getStringList("blocks")) {
                    Launchpad.BlockPos pos = Launchpad.BlockPos.parse(text);
                    if (pos != null) pad.blocks().add(pos);
                    else plugin.getLogger().warning("Launchpad '" + name + "' has a bad block: " + text);
                }
                pad.peak(readVector(section.getConfigurationSection("peak")));
                pad.landing(readVector(section.getConfigurationSection("landing")));
                pads.put(name, pad);
            }
        }
        rebuildIndex();
    }

    public void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (Launchpad pad : pads.values()) {
            String path = "launchpads." + pad.name();
            yaml.set(path + ".world", pad.world());

            List<String> blocks = new ArrayList<>();
            for (Launchpad.BlockPos pos : pad.blocks()) blocks.add(pos.serialize());
            yaml.set(path + ".blocks", blocks);

            writeVector(yaml, path + ".peak", pad.peak());
            writeVector(yaml, path + ".landing", pad.landing());
        }

        try {
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save launchpads.yml: " + e.getMessage());
        }
        rebuildIndex();
    }

    private static Vector readVector(ConfigurationSection section) {
        if (section == null) return null;
        return new Vector(section.getDouble("x"), section.getDouble("y"), section.getDouble("z"));
    }

    private static void writeVector(YamlConfiguration yaml, String path, Vector vector) {
        if (vector == null) return;
        // Two decimals is plenty and keeps the file readable
        yaml.set(path + ".x", round(vector.getX()));
        yaml.set(path + ".y", round(vector.getY()));
        yaml.set(path + ".z", round(vector.getZ()));
    }

    private static double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private void rebuildIndex() {
        byBlock.clear();
        for (Launchpad pad : pads.values()) {
            Map<Launchpad.BlockPos, Launchpad> world = byBlock.computeIfAbsent(pad.world(), k -> new HashMap<>());
            for (Launchpad.BlockPos pos : pad.blocks()) world.put(pos, pad);
        }
    }

    // ------------------------------------------------------------------ Pads

    /** Pad names are lowercase letters, digits, - and _. */
    public static String normaliseName(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        return lower.matches("[a-z0-9_-]{1,32}") ? lower : null;
    }

    public Launchpad get(String name) {
        return pads.get(name);
    }

    public Collection<Launchpad> all() {
        return pads.values();
    }

    public Launchpad create(String name, String world) {
        Launchpad pad = new Launchpad(name, world);
        pads.put(name, pad);
        save();
        return pad;
    }

    public void delete(Launchpad pad) {
        pads.remove(pad.name());
        save();
    }

    /** The pad that owns this block, if any. */
    public Launchpad padAt(Block block) {
        Map<Launchpad.BlockPos, Launchpad> world = byBlock.get(block.getWorld().getName());
        return world == null ? null : world.get(Launchpad.BlockPos.of(block));
    }

    // ------------------------------------------------------------------ Launching

    public boolean isLaunching(Player player) {
        return active.containsKey(player.getUniqueId());
    }

    public boolean isFallProtected(Player player) {
        if (isLaunching(player)) return true;
        Integer until = fallProtectedUntil.get(player.getUniqueId());
        return until != null && Bukkit.getCurrentTick() <= until;
    }

    public boolean canLaunch(Player player) {
        if (isLaunching(player) || player.isFlying() || player.isInsideVehicle()) return false;
        if (player.getGameMode() == GameMode.SPECTATOR) return false;
        Integer until = cooldownUntil.get(player.getUniqueId());
        return until == null || Bukkit.getCurrentTick() > until;
    }

    public void launch(Player player, Launchpad pad) {
        World world = player.getWorld();
        if (!pad.isReady() || !world.getName().equals(pad.world())) return;

        Vector start = player.getLocation().toVector();
        Vector peak = pad.peak();
        Vector landing = pad.landing();

        int ascentTicks = clamp((int) Math.ceil(start.distance(peak) / ASCENT_SPEED), 8, 200);

        double horizontal = Math.hypot(landing.getX() - peak.getX(), landing.getZ() - peak.getZ());
        double vertical = Math.abs(landing.getY() - peak.getY());
        int glideTicks = clamp((int) Math.ceil(Math.max(horizontal / GLIDE_HORIZONTAL_SPEED,
                vertical / GLIDE_VERTICAL_SPEED)), 15, 400);

        int totalTicks = ascentTicks + glideTicks;

        // Pre-compute the whole path so every tick's velocity is just the step to the next point
        Vector[] path = new Vector[totalTicks + 1];
        for (int t = 0; t <= totalTicks; t++) {
            if (t <= ascentTicks) {
                double u = (double) t / ascentTicks;
                path[t] = lerp(start, peak, Math.sin(u * Math.PI / 2));
            } else {
                double u = (double) (t - ascentTicks) / glideTicks;
                path[t] = lerp(peak, landing, u * u * (3 - 2 * u));
            }
        }

        boolean hadAllowFlight = player.getAllowFlight();
        // Allow flight stops the "flying is not enabled" kick while floating;
        // the flight toggle itself is cancelled for launching players
        player.setFlying(false);
        player.setAllowFlight(true);
        player.setFallDistance(0F);
        player.setMetadata(LAUNCHING_METADATA, new FixedMetadataValue(plugin, true));

        Location at = player.getLocation();
        world.playSound(at, Sound.ENTITY_BREEZE_WIND_BURST, 1F, 0.8F);
        world.spawnParticle(Particle.GUST, at.clone().add(0, 0.3, 0), 1);
        world.spawnParticle(Particle.CLOUD, at.clone().add(0, 0.2, 0), 25, 0.4, 0.1, 0.4, 0.08);

        UUID id = player.getUniqueId();
        BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, new Runnable() {
            private int tick = 0;

            @Override
            public void run() {
                if (!player.isOnline() || player.isDead() || !player.getWorld().equals(world)) {
                    stop(player, false);
                    return;
                }

                if (tick >= totalTicks) {
                    player.setVelocity(new Vector());
                    stop(player, true);
                    return;
                }

                Vector step = path[tick + 1].clone().subtract(path[tick]);
                player.setVelocity(step.subtract(inputPush(player)));
                player.setFallDistance(0F);

                Location feet = player.getLocation();
                if (tick < ascentTicks) {
                    world.spawnParticle(Particle.CLOUD, feet, 3, 0.2, 0.1, 0.2, 0.02);
                } else if (tick % 2 == 0) {
                    world.spawnParticle(Particle.CLOUD, feet, 1, 0.25, 0.05, 0.25, 0.01);
                }

                if (tick == ascentTicks) {
                    world.playSound(feet, Sound.ENTITY_BREEZE_IDLE_AIR, 0.8F, 1.2F);
                }

                tick++;
            }
        }, 0L, 1L);

        active.put(id, new ActiveLaunch(task, hadAllowFlight));
    }

    /**
     * Ends a launch. {@code landed} plays the landing effects; otherwise it was cut short
     * (quit, death, teleport, world change, plugin disable).
     */
    public void stop(Player player, boolean landed) {
        ActiveLaunch launch = active.remove(player.getUniqueId());
        if (launch == null) return;

        launch.task().cancel();
        player.removeMetadata(LAUNCHING_METADATA, plugin);
        player.setFallDistance(0F);

        GameMode mode = player.getGameMode();
        if (mode == GameMode.SURVIVAL || mode == GameMode.ADVENTURE) {
            player.setFlying(false);
            player.setAllowFlight(launch.hadAllowFlight());
        }

        int now = Bukkit.getCurrentTick();
        cooldownUntil.put(player.getUniqueId(), now + RELAUNCH_COOLDOWN_TICKS);
        fallProtectedUntil.put(player.getUniqueId(), now + FALL_PROTECTION_TICKS);

        if (landed && player.isOnline()) {
            Location at = player.getLocation();
            player.getWorld().playSound(at, Sound.ENTITY_BREEZE_LAND, 0.8F, 1F);
            player.getWorld().spawnParticle(Particle.CLOUD, at.clone().add(0, 0.1, 0), 12, 0.35, 0.05, 0.35, 0.03);
        }
    }

    public void forget(Player player) {
        stop(player, false);
        cooldownUntil.remove(player.getUniqueId());
        fallProtectedUntil.remove(player.getUniqueId());
    }

    public void disable() {
        for (UUID id : new ArrayList<>(active.keySet())) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) {
                stop(player, false);
            } else {
                active.remove(id).task().cancel();
            }
        }
    }

    /**
     * The push the client adds this tick from WASD while airborne (vanilla moveRelative),
     * so it can be subtracted and the player stays on the path.
     */
    private static Vector inputPush(Player player) {
        Input input = player.getCurrentInput();
        double strafe = (input.isLeft() ? 1 : 0) - (input.isRight() ? 1 : 0);
        double forward = (input.isForward() ? 1 : 0) - (input.isBackward() ? 1 : 0);
        double length = Math.hypot(strafe, forward);
        if (length < 1.0E-4) return new Vector();

        double scale = 0.98 / length * (player.isSprinting() ? 0.026 : 0.02);
        if (player.isSneaking()) scale *= 0.3;
        strafe *= scale;
        forward *= scale;

        double yaw = Math.toRadians(player.getLocation().getYaw());
        double sin = Math.sin(yaw);
        double cos = Math.cos(yaw);
        return new Vector(strafe * cos - forward * sin, 0, forward * cos + strafe * sin);
    }

    private static Vector lerp(Vector from, Vector to, double amount) {
        return from.clone().add(to.clone().subtract(from).multiply(amount));
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
