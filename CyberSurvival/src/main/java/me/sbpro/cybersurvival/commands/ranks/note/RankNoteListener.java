package me.sbpro.cybersurvival.commands.ranks.note;

import java.util.Optional;
import java.util.UUID;

import net.kyori.adventure.text.Component;

import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import me.sbpro.cybersurvival.CyberSurvival;
import me.sbpro.cybersurvival.Messages;
import me.sbpro.cybersurvival.commands.ranks.Rank;
import me.sbpro.cybersurvival.commands.ranks.RankGroups;
import me.sbpro.cybersurvival.commands.ranks.Ranks;

/** Clicking with a Rank Note opens a confirm menu; confirming uses up the note and gives its LuckPerms rank. */
public final class RankNoteListener implements Listener {

    private final CyberSurvival plugin;
    private final RankNoteManager notes;

    public RankNoteListener(CyberSurvival plugin, RankNoteManager notes) {
        this.plugin = plugin;
        this.notes = notes;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() == Action.PHYSICAL) return;

        EquipmentSlot hand = event.getHand();
        if (hand == null) return;

        Player player = event.getPlayer();
        ItemStack item = hand == EquipmentSlot.OFF_HAND
                ? player.getInventory().getItemInOffHand()
                : player.getInventory().getItemInMainHand();

        Optional<RankNoteData> note = notes.read(item);
        if (note.isEmpty()) return;

        event.setCancelled(true);

        Rank rank = usableRank(player, note.get());
        if (rank == null) return;

        player.openInventory(new RankConfirmHolder(note.get(), rank).getInventory());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder(false) instanceof RankConfirmHolder holder)) return;

        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;

        int slot = event.getRawSlot();
        if (slot != RankConfirmHolder.CONFIRM_SLOT && slot != RankConfirmHolder.CANCEL_SLOT) return;
        if (!holder.use()) return;

        boolean confirmed = slot == RankConfirmHolder.CONFIRM_SLOT;
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, confirmed ? 1.0f : 0.8f);
        player.closeInventory();

        if (confirmed) redeem(player, holder.note());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder(false) instanceof RankConfirmHolder) event.setCancelled(true);
    }

    // Rank Notes are paper, so stop them being crafted into books/maps
    @EventHandler
    public void onPrepareCraft(PrepareItemCraftEvent event) {
        for (ItemStack item : event.getInventory().getMatrix()) {
            if (notes.isRankNote(item)) {
                event.getInventory().setResult(null);
                return;
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onCraft(CraftItemEvent event) {
        for (ItemStack item : event.getInventory().getMatrix()) {
            if (notes.isRankNote(item)) {
                event.setCancelled(true);
                event.getWhoClicked().sendMessage(Messages.RANK_NOTE_NO_CRAFT);
                return;
            }
        }
    }

    /** The note's rank if the player can use it right now; otherwise tells them why and returns null. */
    private Rank usableRank(Player player, RankNoteData note) {
        Rank rank = Ranks.byId(note.rankId());
        Component problem = null;

        if (notes.isRedeemed(note.noteId())) {
            problem = Messages.RANK_NOTE_ALREADY_USED;
        } else if (rank == null) {
            problem = Messages.RANK_NOTE_UNKNOWN_RANK;
        } else if (!RankGroups.isAvailable() || !RankGroups.groupExists(rank)) {
            problem = Messages.RANK_NOTE_ERROR;
        } else if (RankGroups.hasAtLeast(player.getUniqueId(), rank)) {
            problem = Messages.rankAlreadyOwned(rank);
        }

        if (problem == null) return rank;
        refuse(player, problem);
        return null;
    }

    private static void refuse(Player player, Component message) {
        player.sendMessage(message);
        player.playSound(Messages.SOUND_ERROR);
    }

    private void redeem(Player player, RankNoteData note) {
        // Everything is checked again: the note may have been used, dropped or traded while the menu was open
        Rank rank = usableRank(player, note);
        if (rank == null) return;

        int slot = findNote(player, note.noteId());
        if (slot == -1) {
            refuse(player, Messages.RANK_NOTE_MISSING);
            return;
        }

        if (!notes.markRedeemed(note.noteId())) {
            refuse(player, Messages.RANK_NOTE_ERROR);
            return;
        }

        ItemStack item = player.getInventory().getItem(slot);
        ItemStack used = item.asOne();
        player.getInventory().setItem(slot, item.getAmount() <= 1 ? null : item.asQuantity(item.getAmount() - 1));

        UUID uuid = player.getUniqueId();
        String name = player.getName();

        // LuckPerms saves on its own thread; come back to the main thread for the result
        RankGroups.grant(uuid, rank).whenComplete((ignored, error) -> {
            if (error != null) {
                plugin.getLogger().severe("Could not give " + name + " (" + uuid + ") the " + rank.id()
                        + " rank from note " + note.noteId() + ": " + error.getMessage());
            } else {
                plugin.getLogger().info(name + " (" + uuid + ") used a " + rank.id() + " rank note (" + note.noteId() + ").");
            }

            if (plugin.isEnabled()) {
                Bukkit.getScheduler().runTask(plugin, () -> finish(uuid, name, rank, note, used, error));
            }
        });
    }

    private void finish(UUID uuid, String name, Rank rank, RankNoteData note, ItemStack used, Throwable error) {
        Player player = Bukkit.getPlayer(uuid);

        if (error == null) {
            if (player != null) {
                player.sendMessage(Messages.rankRedeemed(rank));
                player.playSound(Messages.SOUND_RANK_REDEEMED);
            }
            return;
        }

        // Not saved: make the note usable again and hand it back
        notes.unmarkRedeemed(note.noteId());
        if (player == null) {
            plugin.getLogger().severe(name + " left before their " + rank.id() + " rank note could be returned. "
                    + "Give them a new one with /ranks give.");
            return;
        }
        player.getInventory().addItem(used).values()
                .forEach(left -> player.getWorld().dropItemNaturally(player.getLocation(), left));
        refuse(player, Messages.RANK_NOTE_ERROR);
    }

    /** Slot of the note with this id anywhere in the player's inventory (offhand included), or -1. */
    private int findNote(Player player, UUID noteId) {
        ItemStack[] contents = player.getInventory().getContents();
        for (int slot = 0; slot < contents.length; slot++) {
            Optional<RankNoteData> data = notes.read(contents[slot]);
            if (data.isPresent() && data.get().noteId().equals(noteId)) return slot;
        }
        return -1;
    }
}
