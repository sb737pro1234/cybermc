package me.sbpro.cyberprofiles.friends;

import me.sbpro.cyberprofiles.CyberProfiles;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Stores friendships in friends.yml and pending requests in memory.
 * A friendship is always saved on both players.
 */
public class FriendManager {

    /** How long a friend request stays valid. */
    private static final long REQUEST_TIMEOUT_MILLIS = 5 * 60 * 1000L;

    private final CyberProfiles plugin;

    private File file;
    private FileConfiguration config;

    // target -> (sender -> time sent)
    private final Map<UUID, Map<UUID, Long>> requests = new HashMap<>();

    public FriendManager(CyberProfiles plugin) {
        this.plugin = plugin;

        setupFile();
    }

    private void setupFile() {

        if (!plugin.getDataFolder().exists()) {
            plugin.getDataFolder().mkdirs();
        }

        file = new File(plugin.getDataFolder(), "friends.yml");

        if (!file.exists()) {
            try {
                file.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().severe("Could not create friends.yml!");
                e.printStackTrace();
            }
        }

        config = YamlConfiguration.loadConfiguration(file);
    }

    private void save() {
        try {
            config.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save friends.yml!");
            e.printStackTrace();
        }
    }

    // ------------------------------------------------------------------
    // Friends
    // ------------------------------------------------------------------

    public Set<UUID> getFriends(UUID uuid) {

        Set<UUID> friends = new HashSet<>();

        for (String stored : config.getStringList("players." + uuid + ".friends")) {
            try {
                friends.add(UUID.fromString(stored));
            } catch (IllegalArgumentException ignored) {
                // Skip broken entries.
            }
        }

        return friends;
    }

    public boolean areFriends(UUID first, UUID second) {
        return getFriends(first).contains(second);
    }

    public void addFriend(UUID first, UUID second) {
        addOneWay(first, second);
        addOneWay(second, first);
        save();
    }

    public void removeFriend(UUID first, UUID second) {
        removeOneWay(first, second);
        removeOneWay(second, first);
        save();
    }

    private void addOneWay(UUID owner, UUID friend) {
        List<String> list = config.getStringList("players." + owner + ".friends");
        if (!list.contains(friend.toString())) {
            list.add(friend.toString());
        }
        config.set("players." + owner + ".friends", list);
    }

    private void removeOneWay(UUID owner, UUID friend) {
        List<String> list = config.getStringList("players." + owner + ".friends");
        list.remove(friend.toString());
        config.set("players." + owner + ".friends", list.isEmpty() ? null : list);
    }

    // ------------------------------------------------------------------
    // Requests
    // ------------------------------------------------------------------

    public void addRequest(UUID sender, UUID target) {
        requests.computeIfAbsent(target, key -> new HashMap<>())
                .put(sender, System.currentTimeMillis());
    }

    /** True if sender has a request to target that hasn't expired. */
    public boolean hasRequest(UUID sender, UUID target) {

        Map<UUID, Long> incoming = requests.get(target);

        if (incoming == null) {
            return false;
        }

        Long sentAt = incoming.get(sender);

        if (sentAt == null) {
            return false;
        }

        if (System.currentTimeMillis() - sentAt > REQUEST_TIMEOUT_MILLIS) {
            removeRequest(sender, target);
            return false;
        }

        return true;
    }

    public void removeRequest(UUID sender, UUID target) {

        Map<UUID, Long> incoming = requests.get(target);

        if (incoming == null) {
            return;
        }

        incoming.remove(sender);

        if (incoming.isEmpty()) {
            requests.remove(target);
        }
    }

    /** Senders of every unexpired request to target. */
    public Set<UUID> getIncomingRequests(UUID target) {

        Set<UUID> senders = new HashSet<>();
        Map<UUID, Long> incoming = requests.get(target);

        if (incoming == null) {
            return senders;
        }

        for (UUID sender : Set.copyOf(incoming.keySet())) {
            if (hasRequest(sender, target)) {
                senders.add(sender);
            }
        }

        return senders;
    }
}
