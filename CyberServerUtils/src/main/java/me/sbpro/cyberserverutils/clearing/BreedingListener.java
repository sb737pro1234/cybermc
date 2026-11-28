package me.sbpro.cyberserverutils.clearing;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityBreedEvent;
import org.bukkit.persistence.PersistentDataType;

import me.sbpro.cyberserverutils.CyberServerUtils;

/** Tags bred babies so entity clearing can skip them (protect.bred-mobs). */
public final class BreedingListener implements Listener {

    private final CyberServerUtils plugin;

    public BreedingListener(CyberServerUtils plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreed(EntityBreedEvent event) {
        ClearManager clearManager = plugin.clearManager();
        if (clearManager.settings().protect().bredMobs()) {
            event.getEntity().getPersistentDataContainer().set(clearManager.bredKey(), PersistentDataType.BYTE, (byte) 1);
        }
    }
}
