package me.sbpro.cyberserverutils.lostitems;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import me.sbpro.cyberserverutils.CyberServerUtils;

/**
 * Death drops have no thrower, so they're tagged with who died: items that spawn in the same tick
 * right next to a player's death are theirs. Normal drops already know their thrower.
 */
public final class DeathDropListener implements Listener {

    private static final double MAX_DISTANCE_SQUARED = 4 * 4;

    private record Death(UUID player, Location location, int tick) {}

    private final CyberServerUtils plugin;
    private final List<Death> deaths = new ArrayList<>();

    public DeathDropListener(CyberServerUtils plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        if (!plugin.lostItems().enabled() || event.getKeepInventory()) {
            return;
        }
        if (deaths.isEmpty()) {
            Bukkit.getScheduler().runTask(plugin, deaths::clear);
        }
        deaths.add(new Death(event.getPlayer().getUniqueId(), event.getPlayer().getLocation(), Bukkit.getCurrentTick()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onItemSpawn(ItemSpawnEvent event) {
        if (deaths.isEmpty()) {
            return;
        }
        Location location = event.getLocation();
        int tick = Bukkit.getCurrentTick();
        for (Death death : deaths) {
            if (death.tick() == tick && death.location().getWorld().equals(location.getWorld())
                    && death.location().distanceSquared(location) <= MAX_DISTANCE_SQUARED) {
                LostItemStore store = plugin.lostItems();
                PersistentDataContainer data = event.getEntity().getPersistentDataContainer();
                data.set(store.droppedByKey(), PersistentDataType.STRING, death.player().toString());
                data.set(store.deathKey(), PersistentDataType.BYTE, (byte) 1);
                return;
            }
        }
    }
}
