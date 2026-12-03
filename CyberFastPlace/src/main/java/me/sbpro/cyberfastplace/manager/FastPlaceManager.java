package me.sbpro.cyberfastplace.manager;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Who has fastplace on, and how many blocks they place per click. Not saved (off after a quit or restart). */
public final class FastPlaceManager {

    private final Map<UUID, Integer> activePlayers = new ConcurrentHashMap<>();

    public void enable(UUID uuid, int amount) {
        activePlayers.put(uuid, amount);
    }

    public void disable(UUID uuid) {
        activePlayers.remove(uuid);
    }

    public boolean isEnabled(UUID uuid) {
        return activePlayers.containsKey(uuid);
    }

    public int getAmount(UUID uuid) {
        return activePlayers.getOrDefault(uuid, 0);
    }
}
