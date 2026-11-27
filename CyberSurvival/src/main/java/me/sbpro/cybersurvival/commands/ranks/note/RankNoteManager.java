package me.sbpro.cybersurvival.commands.ranks.note;

import java.io.File;
import java.io.IOException;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import me.sbpro.cybersurvival.Messages;
import me.sbpro.cybersurvival.commands.ranks.Rank;

/**
 * Rank Notes: tradeable paper given with /ranks give. Same security model as CyberKits kit notes:
 * every note has a unique id in its persistent data, and redeemed ids are written to ranknotes.yml
 * (saved before the rank is given, rolled back if the save fails), so copies of a note can only be used once.
 */
public final class RankNoteManager {

    private final Plugin plugin;
    private final File file;
    private final YamlConfiguration data;

    private final NamespacedKey noteIdKey;
    private final NamespacedKey rankKey;

    public RankNoteManager(Plugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "ranknotes.yml");
        this.data = YamlConfiguration.loadConfiguration(file);
        this.noteIdKey = new NamespacedKey(plugin, "rank_note_id");
        this.rankKey = new NamespacedKey(plugin, "rank_note_rank");
    }

    public ItemStack create(Rank rank) {
        ItemStack item = new ItemStack(Messages.RANK_NOTE_MATERIAL);

        item.editMeta(meta -> {
            meta.displayName(Messages.RANK_NOTE_NAME);
            meta.lore(Messages.rankNoteLore(rank));

            PersistentDataContainer pdc = meta.getPersistentDataContainer();
            pdc.set(noteIdKey, PersistentDataType.STRING, UUID.randomUUID().toString());
            pdc.set(rankKey, PersistentDataType.STRING, rank.id());
        });

        return item;
    }

    public Optional<RankNoteData> read(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return Optional.empty();

        PersistentDataContainer pdc = item.getItemMeta().getPersistentDataContainer();
        String noteId = pdc.get(noteIdKey, PersistentDataType.STRING);
        String rankId = pdc.get(rankKey, PersistentDataType.STRING);
        if (noteId == null || rankId == null) return Optional.empty();

        try {
            return Optional.of(new RankNoteData(UUID.fromString(noteId), rankId));
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }

    public boolean isRankNote(ItemStack item) {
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

    /** Makes the note usable again (LuckPerms couldn't save the rank). */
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
            plugin.getLogger().severe("Could not save ranknotes.yml: " + exception.getMessage());
            return false;
        }
    }
}
