package me.sbpro.dimensionlock.dimension;

import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;

import me.sbpro.dimensionlock.Messages;
import me.sbpro.dimensionlock.SBProDimensionLock;

/** Which dimensions are locked and when they unlock. Saved in dimensions.yml. */
public final class DimensionManager {

    private static final class State {
        boolean locked;
        /** Epoch millis, or null for no timer. */
        Long unlockAt;
        /** When the timer was set, for the bossbar progress. */
        Long timerSetAt;
    }

    private final SBProDimensionLock plugin;
    private final File file;
    private final Map<Dimension, State> states = new EnumMap<>(Dimension.class);
    private boolean bossBars = true;

    public DimensionManager(SBProDimensionLock plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "dimensions.yml");
        for (Dimension dimension : Dimension.values()) {
            states.put(dimension, new State());
        }
        load();
    }

    private void load() {
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        bossBars = yaml.getBoolean("bossbars", true);

        for (Dimension dimension : Dimension.values()) {
            State state = states.get(dimension);
            String path = "dimensions." + dimension.id() + ".";
            state.locked = yaml.getBoolean(path + "locked", false);
            state.unlockAt = yaml.contains(path + "unlock-at") ? yaml.getLong(path + "unlock-at") : null;
            state.timerSetAt = yaml.contains(path + "timer-set-at") ? yaml.getLong(path + "timer-set-at") : null;
        }
    }

    public void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("bossbars", bossBars);

        for (Dimension dimension : Dimension.values()) {
            State state = states.get(dimension);
            String path = "dimensions." + dimension.id() + ".";
            yaml.set(path + "locked", state.locked);
            yaml.set(path + "unlock-at", state.unlockAt);
            yaml.set(path + "timer-set-at", state.timerSetAt);
        }

        try {
            plugin.getDataFolder().mkdirs();
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Could not save dimensions.yml: " + e.getMessage());
        }
    }

    // ---------------------------------------------------------------- Reading

    public boolean isLocked(Dimension dimension) {
        return dimension != null && states.get(dimension).locked;
    }

    public boolean isLocked(World world) {
        return isLocked(Dimension.of(world));
    }

    /** When it unlocks, or null if locked with no timer (or not locked). */
    public Instant unlockAt(Dimension dimension) {
        State state = states.get(dimension);
        return state.locked && state.unlockAt != null ? Instant.ofEpochMilli(state.unlockAt) : null;
    }

    /** 1.0 with no timer, otherwise how much of the timer is left. */
    public float timerProgress(Dimension dimension) {
        State state = states.get(dimension);
        if (!state.locked || state.unlockAt == null || state.timerSetAt == null) return 1F;

        long total = state.unlockAt - state.timerSetAt;
        if (total <= 0) return 0F;
        long left = state.unlockAt - System.currentTimeMillis();
        return (float) Math.clamp((double) left / total, 0D, 1D);
    }

    public boolean bossBarsEnabled() {
        return bossBars;
    }

    // --------------------------------------------------------------- Changing

    public void setBossBars(boolean enabled) {
        bossBars = enabled;
        save();
        plugin.bossBars().refreshViewers();
    }

    /** Locks it and sends anyone inside back out. False if it was already locked. */
    public boolean lock(Dimension dimension) {
        State state = states.get(dimension);
        if (state.locked) return false;

        state.locked = true;
        state.unlockAt = null;
        state.timerSetAt = null;
        save();

        plugin.locks().evacuate(dimension);
        plugin.bossBars().refreshViewers();
        return true;
    }

    /** Unlocks it with the title, sound and chat announcement. False if it wasn't locked. */
    public boolean unlock(Dimension dimension) {
        State state = states.get(dimension);
        if (!state.locked) return false;

        state.locked = false;
        state.unlockAt = null;
        state.timerSetAt = null;
        save();

        plugin.bossBars().refreshViewers();

        Bukkit.getServer().sendMessage(Messages.unlockBroadcast(dimension));
        Bukkit.getServer().showTitle(Messages.unlockTitle(dimension));
        Bukkit.getServer().playSound(Messages.SOUND_UNLOCK);
        return true;
    }

    /** Sets when it unlocks, locking it first if needed. */
    public void setUnlockTime(Dimension dimension, Instant unlockAt) {
        lock(dimension);

        State state = states.get(dimension);
        state.unlockAt = unlockAt.toEpochMilli();
        state.timerSetAt = System.currentTimeMillis();
        save();
        plugin.bossBars().update();
    }

    /** Removes the timer; it stays locked. */
    public void clearUnlockTime(Dimension dimension) {
        State state = states.get(dimension);
        state.unlockAt = null;
        state.timerSetAt = null;
        save();
        plugin.bossBars().update();
    }

    /** Every second: unlock anything whose timer has run out. */
    public void tick() {
        long now = System.currentTimeMillis();
        for (Dimension dimension : Dimension.values()) {
            State state = states.get(dimension);
            if (state.locked && state.unlockAt != null && state.unlockAt <= now) {
                unlock(dimension);
            }
        }
    }
}
