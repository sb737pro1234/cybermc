package me.sbpro.cyberserverutils.lostitems;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.UUID;

import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Item;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import me.sbpro.cyberserverutils.CyberServerUtils;

/**
 * Items removed by entity clears, kept in memory for keep-minutes so staff can refund them (/lostitems).
 * Lost on restart.
 */
public final class LostItemStore {

    private final NamespacedKey droppedByKey;
    private final NamespacedKey deathKey;

    // Newest first
    private final Deque<LostItem> items = new ArrayDeque<>();

    private boolean enabled;
    private long keepMillis;
    private int maxItems;

    public LostItemStore(CyberServerUtils plugin) {
        this.droppedByKey = new NamespacedKey(plugin, "dropped_by");
        this.deathKey = new NamespacedKey(plugin, "death_drop");
    }

    public void load(FileConfiguration config) {
        enabled = config.getBoolean("entity-clearing.lost-items.enabled", true);
        keepMillis = Math.max(1, config.getInt("entity-clearing.lost-items.keep-minutes", 10)) * 60_000L;
        maxItems = Math.max(1, config.getInt("entity-clearing.lost-items.max-items", 1000));
        if (!enabled) {
            items.clear();
        }
        prune();
    }

    public boolean enabled() {
        return enabled;
    }

    public void add(Item entity) {
        if (!enabled) {
            return;
        }
        PersistentDataContainer data = entity.getPersistentDataContainer();
        UUID droppedBy = null;
        String tagged = data.get(droppedByKey, PersistentDataType.STRING);
        if (tagged != null) {
            droppedBy = UUID.fromString(tagged);
        } else if (entity.getThrower() != null) {
            droppedBy = entity.getThrower();
        }

        Location location = entity.getLocation();
        items.addFirst(new LostItem(
                entity.getItemStack().clone(),
                droppedBy,
                data.has(deathKey),
                location.getWorld().getName(),
                location.getBlockX(),
                location.getBlockY(),
                location.getBlockZ(),
                System.currentTimeMillis()
        ));
        while (items.size() > maxItems) {
            items.removeLast();
        }
    }

    /** Newest first; only items dropped by filter when it isn't null. */
    public List<LostItem> list(UUID filter) {
        prune();
        return items.stream()
                .filter(item -> filter == null || filter.equals(item.droppedBy()))
                .toList();
    }

    /** False if it was already taken (or expired) since the menu was opened. */
    public boolean remove(LostItem item) {
        return items.remove(item);
    }

    private void prune() {
        long cutoff = System.currentTimeMillis() - keepMillis;
        while (!items.isEmpty() && items.peekLast().clearedAt() < cutoff) {
            items.removeLast();
        }
    }

    public long keepMinutes() {
        return keepMillis / 60_000L;
    }

    NamespacedKey droppedByKey() {
        return droppedByKey;
    }

    NamespacedKey deathKey() {
        return deathKey;
    }
}
