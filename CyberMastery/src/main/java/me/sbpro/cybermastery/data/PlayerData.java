package me.sbpro.cybermastery.data;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * One player's mastery progress.
 *
 * Progress is stored per type id in units (quarter-points, 4 units = 1 point).
 * Coins are paid automatically; "paid" stores per type id the highest level coins were paid for,
 * so lowering and raising a level (admin set/give) never pays the same level twice.
 *
 * Only touched on the main thread; {@link #copy()} makes a snapshot for async saving.
 */
public final class PlayerData {

    private final UUID uuid;
    private String name;
    private final Map<String, Long> progress = new HashMap<>();
    private final Map<String, Integer> paid = new HashMap<>();
    private boolean dirty;

    public PlayerData(UUID uuid, String name) {
        this.uuid = uuid;
        this.name = name;
    }

    public UUID uuid() {
        return uuid;
    }

    public String name() {
        return name;
    }

    public void setName(String name) {
        if (name != null && !name.equals(this.name)) {
            this.name = name;
            dirty = true;
        }
    }

    // =============================================================
    // Progress
    // =============================================================

    public long units(String typeId) {
        return progress.getOrDefault(typeId, 0L);
    }

    public void addUnits(String typeId, long amount) {
        if (amount <= 0) {
            return;
        }
        progress.merge(typeId, amount, (a, b) -> {
            long sum = a + b;
            return sum < 0 ? Long.MAX_VALUE : sum; // overflow guard
        });
        dirty = true;
    }

    /** Admin: sets a type's progress exactly. */
    public void setUnits(String typeId, long units) {
        if (units <= 0) {
            progress.remove(typeId);
        } else {
            progress.put(typeId, units);
        }
        dirty = true;
    }

    /** Admin: removes a type's progress and its paid coins record (re-levelling pays again). */
    public void reset(String typeId) {
        progress.remove(typeId);
        paid.remove(typeId);
        dirty = true;
    }

    /** Admin: removes all progress and paid coins records. */
    public void resetAll() {
        progress.clear();
        paid.clear();
        dirty = true;
    }

    // =============================================================
    // Coins
    // =============================================================

    /** The highest level of this type that coins have been paid for. */
    public int paidLevel(String typeId) {
        return paid.getOrDefault(typeId, 0);
    }

    public void setPaidLevel(String typeId, int level) {
        if (level <= 0) {
            paid.remove(typeId);
        } else {
            paid.put(typeId, level);
        }
        dirty = true;
    }

    // =============================================================
    // Saving
    // =============================================================

    public boolean isDirty() {
        return dirty;
    }

    public void markClean() {
        dirty = false;
    }

    /** A snapshot that can safely be written on another thread. */
    public PlayerData copy() {
        PlayerData copy = new PlayerData(uuid, name);
        copy.progress.putAll(progress);
        copy.paid.putAll(paid);
        return copy;
    }

    public YamlConfiguration toYaml() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("name", name);
        progress.forEach((id, units) -> yaml.set("progress." + id, units));
        paid.forEach((id, level) -> yaml.set("paid." + id, level));
        return yaml;
    }

    /** Old files may still have a "claimed" section from when rewards were claimed; it's ignored and dropped on save. */
    public static PlayerData fromYaml(UUID uuid, String fallbackName, YamlConfiguration yaml) {
        PlayerData data = new PlayerData(uuid, yaml.getString("name", fallbackName));

        ConfigurationSection progressSection = yaml.getConfigurationSection("progress");
        if (progressSection != null) {
            for (String id : progressSection.getKeys(false)) {
                data.progress.put(id, progressSection.getLong(id));
            }
        }

        ConfigurationSection paidSection = yaml.getConfigurationSection("paid");
        if (paidSection != null) {
            for (String id : paidSection.getKeys(false)) {
                data.paid.put(id, paidSection.getInt(id));
            }
        }

        if (fallbackName != null) {
            data.setName(fallbackName);
        }

        return data;
    }
}
