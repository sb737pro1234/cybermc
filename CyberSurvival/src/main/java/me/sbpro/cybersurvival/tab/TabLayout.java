package me.sbpro.cybersurvival.tab;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import net.kyori.adventure.text.Component;

import org.bukkit.entity.Player;

import me.sbpro.cybersurvival.Messages;

/**
 * The fixed 60-slot tab list. Real players are unlisted and every slot is a fake entry showing a player
 * (their skin, name and ping) or an empty slot (blank, TAB's default skin, 0 ping). Fake entries are always
 * survival, so spectators never show greyed out. Only changed slots are sent each refresh.
 */
final class TabLayout {

    /** One player as the tab list shows them. */
    record Shown(UUID id, TabPackets.Skin skin, Component name, int ping) {}

    private static final UUID[] SLOT_IDS = new UUID[TabConfig.SLOTS];

    static {
        for (int slot = 0; slot < TabConfig.SLOTS; slot++) {
            SLOT_IDS[slot] = UUID.nameUUIDFromBytes(("CyberSurvivalTab:" + slot).getBytes(StandardCharsets.UTF_8));
        }
    }

    /** What each viewer currently has in each slot. */
    private final Map<UUID, TabPackets.Entry[]> sent = new HashMap<>();

    /** Fills the slots for one viewer from the sorted players they can see and sends the differences. */
    void update(Player viewer, List<Player> sorted, Map<UUID, Shown> shown, List<TabConfig.Group> groups) {
        TabPackets.Entry[] wanted = new TabPackets.Entry[TabConfig.SLOTS];

        // Players go into the first group they match
        Map<TabConfig.Group, List<Shown>> byGroup = new HashMap<>();
        for (Player player : sorted) {
            for (TabConfig.Group group : groups) {
                if (group.permission() == null || player.hasPermission(group.permission())) {
                    byGroup.computeIfAbsent(group, key -> new ArrayList<>()).add(shown.get(player.getUniqueId()));
                    break;
                }
            }
        }

        for (TabConfig.Group group : groups) {
            List<Shown> members = byGroup.getOrDefault(group, List.of());
            int size = group.last() - group.first() + 1;
            boolean overflow = members.size() > size;
            for (int index = 0; index < size; index++) {
                int slot = group.first() + index;
                if (overflow && index == size - 1) {
                    wanted[slot] = entry(slot, TabPackets.EMPTY_SKIN, Messages.tabMorePlayers(members.size() - index), 0);
                } else if (index < members.size()) {
                    Shown member = members.get(index);
                    wanted[slot] = entry(slot, member.skin(), member.name(), member.ping());
                }
            }
        }
        for (int slot = 0; slot < TabConfig.SLOTS; slot++) {
            if (wanted[slot] == null) wanted[slot] = entry(slot, TabPackets.EMPTY_SKIN, Component.empty(), 0);
        }

        TabPackets.Entry[] current = sent.get(viewer.getUniqueId());
        if (current == null) {
            TabPackets.add(viewer, List.of(wanted));
            sent.put(viewer.getUniqueId(), wanted);
            return;
        }

        // A new skin needs the entry re-added; a new name or ping is a plain update
        List<UUID> remove = new ArrayList<>();
        List<TabPackets.Entry> add = new ArrayList<>();
        List<TabPackets.Entry> update = new ArrayList<>();
        for (int slot = 0; slot < TabConfig.SLOTS; slot++) {
            TabPackets.Entry was = current[slot];
            TabPackets.Entry now = wanted[slot];
            if (!Objects.equals(was.skin(), now.skin())) {
                remove.add(now.id());
                add.add(now);
            } else if (!was.name().equals(now.name()) || was.ping() != now.ping()) {
                update.add(now);
            }
        }
        TabPackets.remove(viewer, remove);
        TabPackets.add(viewer, add);
        TabPackets.update(viewer, update);
        sent.put(viewer.getUniqueId(), wanted);
    }

    /** Takes the fake entries away again (layout turned off, or plugin disabling). */
    void clear(Player viewer) {
        if (sent.remove(viewer.getUniqueId()) != null) {
            TabPackets.remove(viewer, List.of(SLOT_IDS));
        }
    }

    /** Forgets a viewer who left (their client is gone, nothing to send). */
    void forget(UUID viewer) {
        sent.remove(viewer);
    }

    /** Slot 1 has the highest list order so the client keeps them in slot order. */
    private static TabPackets.Entry entry(int slot, TabPackets.Skin skin, Component name, int ping) {
        return new TabPackets.Entry(SLOT_IDS[slot], skin, name, ping, TabConfig.SLOTS - slot);
    }
}
