package me.sbpro.cyberchat.tags;

import me.sbpro.cyberchat.CyberChat;
import net.kyori.adventure.text.Component;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Tags live in tags.yml (tags.&lt;id&gt;.name / .display, in creation order) and each player's
 * equipped tag in playertags.yml (players.&lt;uuid&gt;). Both are kept in memory so chat
 * (which runs off the main thread) never touches the files. Every change is saved straight away.
 */
public class TagManager {

    public static final Pattern VALID_NAME = Pattern.compile("[A-Za-z0-9_-]{1,32}");

    /** Longest shown tag text, colour codes not counted. */
    public static final int MAX_DISPLAY_LENGTH = 24;

    private final CyberChat plugin;
    private final File tagsFile;
    private final File playersFile;
    private YamlConfiguration tagsData;
    private YamlConfiguration playersData;

    // Replaced as a whole on every change, so chat threads always see a complete map
    private volatile Map<String, Tag> tags = Map.of();
    private final Map<UUID, String> equipped = new ConcurrentHashMap<>();

    public TagManager(CyberChat plugin) {
        this.plugin = plugin;
        this.tagsFile = new File(plugin.getDataFolder(), "tags.yml");
        this.playersFile = new File(plugin.getDataFolder(), "playertags.yml");
        reload();
    }

    public void reload() {
        tagsData = YamlConfiguration.loadConfiguration(tagsFile);
        playersData = YamlConfiguration.loadConfiguration(playersFile);

        Map<String, Tag> loaded = new LinkedHashMap<>();
        ConfigurationSection section = tagsData.getConfigurationSection("tags");
        if (section != null) {
            for (String id : section.getKeys(false)) {
                String name = section.getString(id + ".name", id);
                String display = section.getString(id + ".display", name);
                loaded.put(id, new Tag(id, name, display));
            }
        }
        tags = Collections.unmodifiableMap(loaded);

        equipped.clear();
        ConfigurationSection players = playersData.getConfigurationSection("players");
        if (players != null) {
            for (String key : players.getKeys(false)) {
                try {
                    String id = players.getString(key);
                    if (id != null && tags.containsKey(id)) equipped.put(UUID.fromString(key), id);
                } catch (IllegalArgumentException ignored) {
                    // not a uuid
                }
            }
        }
    }

    // ==========================================
    // Tags
    // ==========================================

    public List<Tag> getTags() {
        return new ArrayList<>(tags.values());
    }

    public Tag getTag(String name) {
        return name == null ? null : tags.get(name.toLowerCase());
    }

    /** @return false if a tag with that name already exists or it couldn't be saved */
    public boolean create(String name, String display) {
        String id = name.toLowerCase();
        if (tags.containsKey(id)) return false;

        tagsData.set("tags." + id + ".name", name);
        tagsData.set("tags." + id + ".display", display);
        if (!save(tagsData, tagsFile)) {
            tagsData.set("tags." + id, null);
            return false;
        }

        Map<String, Tag> updated = new LinkedHashMap<>(tags);
        updated.put(id, new Tag(id, name, display));
        tags = Collections.unmodifiableMap(updated);
        return true;
    }

    /** Changes the shown text of an existing tag. */
    public boolean edit(String name, String display) {
        Tag tag = getTag(name);
        if (tag == null) return false;

        tagsData.set("tags." + tag.id() + ".display", display);
        if (!save(tagsData, tagsFile)) {
            tagsData.set("tags." + tag.id() + ".display", tag.display());
            return false;
        }

        Map<String, Tag> updated = new LinkedHashMap<>(tags);
        updated.put(tag.id(), new Tag(tag.id(), tag.name(), display));
        tags = Collections.unmodifiableMap(updated);
        return true;
    }

    /** Deletes the tag and unequips it from everyone. LuckPerms permissions are left alone. */
    public boolean remove(String name) {
        Tag tag = getTag(name);
        if (tag == null) return false;

        tagsData.set("tags." + tag.id(), null);
        save(tagsData, tagsFile);

        Map<String, Tag> updated = new LinkedHashMap<>(tags);
        updated.remove(tag.id());
        tags = Collections.unmodifiableMap(updated);

        boolean changed = equipped.values().removeIf(tag.id()::equals);
        ConfigurationSection players = playersData.getConfigurationSection("players");
        if (players != null) {
            for (String key : players.getKeys(false)) {
                if (tag.id().equals(players.getString(key))) {
                    players.set(key, null);
                    changed = true;
                }
            }
        }
        if (changed) save(playersData, playersFile);
        return true;
    }

    // ==========================================
    // Equipped tags
    // ==========================================

    /** The player's equipped tag, even if they've since lost its permission. */
    public Tag getEquipped(UUID uuid) {
        String id = equipped.get(uuid);
        return id == null ? null : tags.get(id);
    }

    /** Equips a tag, or removes theirs when {@code tag} is null. */
    public void setEquipped(UUID uuid, Tag tag) {
        if (tag == null) {
            equipped.remove(uuid);
            playersData.set("players." + uuid, null);
        } else {
            equipped.put(uuid, tag.id());
            playersData.set("players." + uuid, tag.id());
        }
        save(playersData, playersFile);
    }

    /** The tag shown in chat: only while they still have its permission, otherwise nothing. */
    public Component chatTag(Player player) {
        Tag tag = getEquipped(player.getUniqueId());
        if (tag == null || !player.hasPermission(tag.permission())) return Component.empty();
        return tag.component();
    }

    private boolean save(YamlConfiguration data, File file) {
        try {
            plugin.getDataFolder().mkdirs();
            data.save(file);
            return true;
        } catch (IOException exception) {
            plugin.getLogger().severe("Could not save " + file.getName() + ": " + exception.getMessage());
            return false;
        }
    }
}
