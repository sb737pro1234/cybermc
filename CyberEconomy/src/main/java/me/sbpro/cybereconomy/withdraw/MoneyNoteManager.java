package me.sbpro.cybereconomy.withdraw;

import java.io.File;
import java.io.IOException;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import me.sbpro.cybereconomy.Messages;
import me.sbpro.cybereconomy.util.MenuItems;

/**
 * Money notes: paper worth an amount of Vault money. Same security model as CyberCoins bank notes:
 * every note has a unique id in its persistent data, and redeemed ids are written to moneynotes.yml
 * (saved before the money is given, rolled back if the save fails), so copies of a note can only be used once.
 */
public final class MoneyNoteManager {

    private final Plugin plugin;
    private final File file;
    private final YamlConfiguration data;

    private final NamespacedKey noteIdKey;
    private final NamespacedKey amountKey;
    private final NamespacedKey withdrawnByUuidKey;
    private final NamespacedKey withdrawnByNameKey;

    public MoneyNoteManager(Plugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "moneynotes.yml");
        this.data = YamlConfiguration.loadConfiguration(file);

        this.noteIdKey = new NamespacedKey(plugin, "money_note_id");
        this.amountKey = new NamespacedKey(plugin, "money_note_amount");
        this.withdrawnByUuidKey = new NamespacedKey(plugin, "money_note_withdrawn_by_uuid");
        this.withdrawnByNameKey = new NamespacedKey(plugin, "money_note_withdrawn_by_name");
    }

    /** A note from /withdraw, showing who withdrew it. */
    public ItemStack create(Player player, double amount) {
        return create(amount, player);
    }

    /** A note from /banknote give (crate rewards etc.): no "Withdrawn by". */
    public ItemStack createGiven(double amount) {
        return create(amount, null);
    }

    private ItemStack create(double amount, Player withdrawnBy) {
        ItemStack item = new ItemStack(Messages.MONEY_NOTE_MATERIAL);

        item.editMeta(meta -> {
            meta.displayName(MenuItems.noItalic(Messages.moneyNoteName()));
            String withdrawnByName = withdrawnBy == null ? null : withdrawnBy.getName();
            meta.lore(Messages.moneyNoteLore(amount, withdrawnByName).stream().map(MenuItems::noItalic).toList());

            PersistentDataContainer pdc = meta.getPersistentDataContainer();
            pdc.set(noteIdKey, PersistentDataType.STRING, UUID.randomUUID().toString());
            pdc.set(amountKey, PersistentDataType.DOUBLE, amount);
            if (withdrawnBy != null) {
                pdc.set(withdrawnByUuidKey, PersistentDataType.STRING, withdrawnBy.getUniqueId().toString());
                pdc.set(withdrawnByNameKey, PersistentDataType.STRING, withdrawnBy.getName());
            }
        });

        return item;
    }

    public Optional<MoneyNoteData> read(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return Optional.empty();

        PersistentDataContainer pdc = item.getItemMeta().getPersistentDataContainer();

        String noteId = pdc.get(noteIdKey, PersistentDataType.STRING);
        Double amount = pdc.get(amountKey, PersistentDataType.DOUBLE);
        String withdrawnByUuid = pdc.get(withdrawnByUuidKey, PersistentDataType.STRING);
        String withdrawnByName = pdc.get(withdrawnByNameKey, PersistentDataType.STRING);

        if (noteId == null || amount == null
                || amount <= 0 || amount.isNaN() || amount.isInfinite()) {
            return Optional.empty();
        }

        try {
            return Optional.of(new MoneyNoteData(
                    UUID.fromString(noteId),
                    amount,
                    withdrawnByUuid == null ? null : UUID.fromString(withdrawnByUuid),
                    withdrawnByName
            ));
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }

    public boolean isMoneyNote(ItemStack item) {
        return read(item).isPresent();
    }

    public synchronized boolean isRedeemed(UUID noteId) {
        return data.getBoolean("redeemed." + noteId, false);
    }

    /** Marks the note as used and saves. Returns false (and changes nothing) if it was already used or the save failed. */
    public synchronized boolean markRedeemed(UUID noteId) {
        if (isRedeemed(noteId)) return false;

        String path = "redeemed." + noteId;
        data.set(path, true);

        if (!saveInternal()) {
            data.set(path, null);
            return false;
        }
        return true;
    }

    /** Undoes markRedeemed when the Vault deposit fails, so the note still works. */
    public synchronized void unmarkRedeemed(UUID noteId) {
        data.set("redeemed." + noteId, null);
        saveInternal();
    }

    public synchronized void save() {
        saveInternal();
    }

    private boolean saveInternal() {
        try {
            plugin.getDataFolder().mkdirs();
            data.save(file);
            return true;
        } catch (IOException exception) {
            plugin.getLogger().severe("Could not save moneynotes.yml: " + exception.getMessage());
            return false;
        }
    }
}
