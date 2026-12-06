package me.sbpro.cyberchat.tags.note;

import me.sbpro.cyberchat.CyberChat;
import me.sbpro.cyberchat.Messages;
import me.sbpro.cyberchat.tags.Tag;
import me.sbpro.cyberchat.tags.TagManager;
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

import java.util.Optional;
import java.util.UUID;

/**
 * Clicking with a Tag Note opens a confirm menu; confirming uses up the note,
 * gives cyber.tags.&lt;id&gt; through LuckPerms and equips the tag.
 */
public final class TagNoteListener implements Listener {

    private final CyberChat plugin;
    private final TagManager tags;
    private final TagNoteManager notes;

    public TagNoteListener(CyberChat plugin, TagManager tags, TagNoteManager notes) {
        this.plugin = plugin;
        this.tags = tags;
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

        Optional<TagNoteData> note = notes.read(item);
        if (note.isEmpty()) return;

        event.setCancelled(true);

        Tag tag = usableTag(player, note.get());
        if (tag == null) return;

        player.openInventory(new TagConfirmHolder(note.get(), tag).getInventory());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder(false) instanceof TagConfirmHolder holder)) return;

        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;

        int slot = event.getRawSlot();
        if (slot != TagConfirmHolder.CONFIRM_SLOT && slot != TagConfirmHolder.CANCEL_SLOT) return;
        if (!holder.use()) return;

        boolean confirmed = slot == TagConfirmHolder.CONFIRM_SLOT;
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1.0f, confirmed ? 1.0f : 0.8f);
        player.closeInventory();

        if (confirmed) redeem(player, holder.note());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder(false) instanceof TagConfirmHolder) event.setCancelled(true);
    }

    // Tag Notes are paper, so stop them being crafted into books/maps
    @EventHandler
    public void onPrepareCraft(PrepareItemCraftEvent event) {
        for (ItemStack item : event.getInventory().getMatrix()) {
            if (notes.isTagNote(item)) {
                event.getInventory().setResult(null);
                return;
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onCraft(CraftItemEvent event) {
        for (ItemStack item : event.getInventory().getMatrix()) {
            if (notes.isTagNote(item)) {
                event.setCancelled(true);
                event.getWhoClicked().sendMessage(Messages.TAG_NOTE_NO_CRAFT);
                return;
            }
        }
    }

    /** The note's tag if the player can use it right now; otherwise tells them why and returns null. */
    private Tag usableTag(Player player, TagNoteData note) {
        Tag tag = tags.getTag(note.tagId());
        Component problem = null;

        if (notes.isRedeemed(note.noteId())) {
            problem = Messages.TAG_NOTE_ALREADY_USED;
        } else if (tag == null) {
            problem = Messages.TAG_NOTE_UNKNOWN_TAG;
        } else if (!TagPermissions.isAvailable()) {
            problem = Messages.TAG_NOTE_ERROR;
        } else if (player.hasPermission(tag.permission())) {
            problem = Messages.tagAlreadyOwned(tag);
        }

        if (problem == null) return tag;
        refuse(player, problem);
        return null;
    }

    private static void refuse(Player player, Component message) {
        player.sendMessage(message);
        player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1, 1);
    }

    private void redeem(Player player, TagNoteData note) {
        // Everything is checked again: the note may have been used, dropped or traded while the menu was open
        Tag tag = usableTag(player, note);
        if (tag == null) return;

        int slot = findNote(player, note.noteId());
        if (slot == -1) {
            refuse(player, Messages.TAG_NOTE_MISSING);
            return;
        }

        if (!notes.markRedeemed(note.noteId())) {
            refuse(player, Messages.TAG_NOTE_ERROR);
            return;
        }

        ItemStack item = player.getInventory().getItem(slot);
        ItemStack used = item.asOne();
        player.getInventory().setItem(slot, item.getAmount() <= 1 ? null : item.asQuantity(item.getAmount() - 1));

        UUID uuid = player.getUniqueId();
        String name = player.getName();

        // LuckPerms saves on its own thread; come back to the main thread for the result
        TagPermissions.grant(uuid, tag).whenComplete((ignored, error) -> {
            if (error != null) {
                plugin.getLogger().severe("Could not give " + name + " (" + uuid + ") the " + tag.id()
                        + " tag from note " + note.noteId() + ": " + error.getMessage());
            } else {
                plugin.getLogger().info(name + " (" + uuid + ") used a " + tag.id() + " tag note (" + note.noteId() + ").");
            }

            if (plugin.isEnabled()) {
                Bukkit.getScheduler().runTask(plugin, () -> finish(uuid, name, tag, note, used, error));
            }
        });
    }

    private void finish(UUID uuid, String name, Tag tag, TagNoteData note, ItemStack used, Throwable error) {
        Player player = Bukkit.getPlayer(uuid);

        if (error == null) {
            tags.setEquipped(uuid, tag);
            if (player != null) {
                player.sendMessage(Messages.tagRedeemed(tag));
                player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.2f);
            }
            return;
        }

        // Not saved: make the note usable again and hand it back
        notes.unmarkRedeemed(note.noteId());
        if (player == null) {
            plugin.getLogger().severe(name + " left before their " + tag.id() + " tag note could be returned. "
                    + "Give them a new one with /tags give.");
            return;
        }
        player.getInventory().addItem(used).values()
                .forEach(left -> player.getWorld().dropItemNaturally(player.getLocation(), left));
        refuse(player, Messages.TAG_NOTE_ERROR);
    }

    /** Slot of the note with this id anywhere in the player's inventory (offhand included), or -1. */
    private int findNote(Player player, UUID noteId) {
        ItemStack[] contents = player.getInventory().getContents();
        for (int slot = 0; slot < contents.length; slot++) {
            Optional<TagNoteData> data = notes.read(contents[slot]);
            if (data.isPresent() && data.get().noteId().equals(noteId)) return slot;
        }
        return -1;
    }
}
