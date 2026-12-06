package me.sbpro.cyberchat.tags;

import me.sbpro.cyberchat.Messages;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

/** Clicks in the /tags menu. Every click re-checks the permission, then the menu reopens on the same page. */
public final class TagMenuListener implements Listener {

    private final TagManager manager;

    public TagMenuListener(TagManager manager) {
        this.manager = manager;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder(false) instanceof TagMenu menu)) return;

        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;

        int slot = event.getRawSlot();
        if (slot < 0 || slot >= 54) return;

        // Pages
        if (slot == TagMenu.PREVIOUS_SLOT && menu.page() > 0) {
            click(player);
            TagMenu.open(player, manager, menu.page() - 1);
            return;
        }
        if (slot == TagMenu.NEXT_SLOT && menu.page() < menu.pages() - 1) {
            click(player);
            TagMenu.open(player, manager, menu.page() + 1);
            return;
        }

        // No tag
        if (slot == TagMenu.NO_TAG_SLOT) {
            if (manager.getEquipped(player.getUniqueId()) != null) {
                manager.setEquipped(player.getUniqueId(), null);
                player.sendMessage(Messages.TAG_UNEQUIPPED);
            }
            player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1, 1);
            TagMenu.open(player, manager, menu.page());
            return;
        }

        // A tag
        String id = menu.tagAt(slot);
        if (id == null) return;

        Tag tag = manager.getTag(id);
        if (tag == null) {
            deny(player, Messages.TAG_NO_LONGER_EXISTS);
        } else if (!player.hasPermission(tag.permission())) {
            deny(player, Messages.TAG_LOCKED);
        } else if (!tag.equals(manager.getEquipped(player.getUniqueId()))) {
            manager.setEquipped(player.getUniqueId(), tag);
            player.sendMessage(Messages.tagEquipped(tag));
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1, 1);
        }
        TagMenu.open(player, manager, menu.page());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder(false) instanceof TagMenu) event.setCancelled(true);
    }

    private static void click(Player player) {
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1, 1);
    }

    private static void deny(Player player, net.kyori.adventure.text.Component message) {
        player.sendMessage(message);
        player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1, 1);
    }
}
