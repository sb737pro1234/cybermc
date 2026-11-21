package me.sbpro.cybereconomyplus.withdraw;

import java.util.Optional;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import me.sbpro.cybereconomyplus.CyberEconomyPlus;
import me.sbpro.cybereconomyplus.Messages;

/** Right-click (or left-click) a money note to redeem it. Anyone holding the note can redeem it. */
public final class MoneyNoteListener implements Listener {

    private final CyberEconomyPlus plugin;

    public MoneyNoteListener(CyberEconomyPlus plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteract(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action == Action.PHYSICAL) return;

        EquipmentSlot hand = event.getHand();
        if (hand == null) return;

        Player player = event.getPlayer();
        ItemStack item = hand == EquipmentSlot.OFF_HAND
                ? player.getInventory().getItemInOffHand()
                : player.getInventory().getItemInMainHand();

        MoneyNoteManager notes = plugin.moneyNotes();
        Optional<MoneyNoteData> optionalData = notes.read(item);
        if (optionalData.isEmpty()) return;

        event.setCancelled(true);
        MoneyNoteData note = optionalData.get();

        if (notes.isRedeemed(note.noteId())) {
            player.sendMessage(Messages.MONEY_NOTE_ALREADY_USED);
            player.playSound(Messages.SOUND_ERROR);
            return;
        }

        if (!notes.markRedeemed(note.noteId())) {
            player.sendMessage(Messages.MONEY_NOTE_ERROR);
            player.playSound(Messages.SOUND_ERROR);
            return;
        }

        if (!plugin.economy().depositPlayer(player, note.amount()).transactionSuccess()) {
            notes.unmarkRedeemed(note.noteId());
            player.sendMessage(Messages.MONEY_NOTE_ERROR);
            player.playSound(Messages.SOUND_ERROR);
            return;
        }

        ItemStack remaining = consumeOne(item);
        if (hand == EquipmentSlot.OFF_HAND) {
            player.getInventory().setItemInOffHand(remaining);
        } else {
            player.getInventory().setItemInMainHand(remaining);
        }

        player.sendMessage(Messages.moneyNoteRedeemed(note.amount()));
        player.playSound(Messages.SOUND_MONEY);
    }

    // Money notes are paper, so stop them being crafted into books/maps
    @EventHandler
    public void onPrepareCraft(PrepareItemCraftEvent event) {
        for (ItemStack item : event.getInventory().getMatrix()) {
            if (plugin.moneyNotes().isMoneyNote(item)) {
                event.getInventory().setResult(null);
                return;
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onCraft(CraftItemEvent event) {
        for (ItemStack item : event.getInventory().getMatrix()) {
            if (plugin.moneyNotes().isMoneyNote(item)) {
                event.setCancelled(true);
                event.getWhoClicked().sendMessage(Messages.MONEY_NOTE_NO_CRAFT);
                return;
            }
        }
    }

    private static ItemStack consumeOne(ItemStack item) {
        if (item.getAmount() <= 1) return null;

        ItemStack result = item.clone();
        result.setAmount(item.getAmount() - 1);
        return result;
    }
}
