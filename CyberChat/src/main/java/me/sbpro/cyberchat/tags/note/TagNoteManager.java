package me.sbpro.cyberchat.tags.note;

import me.sbpro.cyberchat.Messages;
import me.sbpro.cyberchat.tags.Tag;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.io.IOException;
import java.util.Optional;
import java.util.UUID;

/**
 * Tag Notes: tradeable paper given with /tags give. Same security model as CyberSurvival's rank notes:
 * every note has a unique id in its persistent data, and redeemed ids are written to tagnotes.yml
 * (saved before the permission is given, rolled back if that fails), so copies of a note can only be used once.
 */
public final class TagNoteManager {

    private final Plugin plugin;
    private final File file;
    private final YamlConfiguration data;

    private final NamespacedKey noteIdKey;
    private final NamespacedKey tagKey;

    public TagNoteManager(Plugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "tagnotes.yml");
        this.data = YamlConfiguration.loadConfiguration(file);
        this.noteIdKey = new NamespacedKey(plugin, "tag_note_id");
        this.tagKey = new NamespacedKey(plugin, "tag_note_tag");
    }

    public ItemStack create(Tag tag) {
        ItemStack item = new ItemStack(Messages.TAG_NOTE_MATERIAL);

        item.editMeta(meta -> {
            meta.displayName(Messages.TAG_NOTE_NAME);
            meta.lore(Messages.tagNoteLore(tag));

            PersistentDataContainer pdc = meta.getPersistentDataContainer();
            pdc.set(noteIdKey, PersistentDataType.STRING, UUID.randomUUID().toString());
            pdc.set(tagKey, PersistentDataType.STRING, tag.id());
        });

        return item;
    }

    public Optional<TagNoteData> read(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return Optional.empty();

        PersistentDataContainer pdc = item.getItemMeta().getPersistentDataContainer();
        String noteId = pdc.get(noteIdKey, PersistentDataType.STRING);
        String tagId = pdc.get(tagKey, PersistentDataType.STRING);
        if (noteId == null || tagId == null) return Optional.empty();

        try {
            return Optional.of(new TagNoteData(UUID.fromString(noteId), tagId));
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }

    public boolean isTagNote(ItemStack item) {
        return read(item).isPresent();
    }

    public boolean isRedeemed(UUID noteId) {
        return data.getBoolean("redeemed." + noteId, false);
    }

    /** Marks the note as used and saves. Returns false (and changes nothing) if it was already used or the save failed. */
    public boolean markRedeemed(UUID noteId) {
        if (isRedeemed(noteId)) return false;

        data.set("redeemed." + noteId, true);
        if (!save()) {
            data.set("redeemed." + noteId, null);
            return false;
        }
        return true;
    }

    /** Makes the note usable again (LuckPerms couldn't save the permission). */
    public void unmarkRedeemed(UUID noteId) {
        data.set("redeemed." + noteId, null);
        save();
    }

    private boolean save() {
        try {
            plugin.getDataFolder().mkdirs();
            data.save(file);
            return true;
        } catch (IOException exception) {
            plugin.getLogger().severe("Could not save tagnotes.yml: " + exception.getMessage());
            return false;
        }
    }
}
