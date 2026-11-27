package me.sbpro.cybersurvival.commands.ranks.note;

import java.util.List;

import net.kyori.adventure.text.Component;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import me.sbpro.cybersurvival.Messages;
import me.sbpro.cybersurvival.commands.ranks.Rank;

/**
 * The standard Cyber confirm menu (27 slots: cancel 10 | rank 13 | confirm 16) shown before a Rank Note is used.
 * Only the note's id is kept: the note itself stays in the player's inventory until they confirm.
 */
public final class RankConfirmHolder implements InventoryHolder {

    public static final int CANCEL_SLOT = 10;
    public static final int DISPLAY_SLOT = 13;
    public static final int CONFIRM_SLOT = 16;

    private final Inventory inventory;
    private final RankNoteData note;
    private boolean used;

    public RankConfirmHolder(RankNoteData note, Rank rank) {
        this.note = note;
        this.inventory = Bukkit.createInventory(this, 27, Messages.RANK_CONFIRM_TITLE);

        inventory.setItem(CANCEL_SLOT, item(Material.RED_STAINED_GLASS_PANE,
                Messages.CONFIRM_CANCEL, Messages.RANK_CANCEL_LORE));
        // Looks like the note, but has no note id on it
        inventory.setItem(DISPLAY_SLOT, item(Messages.RANK_NOTE_MATERIAL,
                Messages.RANK_NOTE_NAME, Messages.rankConfirmDisplayLore(rank)));
        inventory.setItem(CONFIRM_SLOT, item(Material.GREEN_STAINED_GLASS_PANE,
                Messages.CONFIRM_ACCEPT, Messages.RANK_CONFIRM_LORE));
    }

    public RankNoteData note() {
        return note;
    }

    /** True the first time only, so a menu can't be confirmed or cancelled twice. */
    public boolean use() {
        if (used) return false;
        used = true;
        return true;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    private static ItemStack item(Material material, Component name, List<Component> lore) {
        ItemStack item = new ItemStack(material);
        item.editMeta(meta -> {
            meta.displayName(name);
            meta.lore(lore);
        });
        return item;
    }
}
