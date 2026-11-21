package me.sbpro.cybersurvival.commands.enderchest;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.EnderChest;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;

public class EnderChestListener implements Listener {

    private final EnderChestManager manager;

    public EnderChestListener(EnderChestManager manager) {
        this.manager = manager;
    }

    // Right-clicking an ender chest opens ours instead of the vanilla one.
    // HIGH so claim / protection plugins get to deny the click first.
    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getHand() != EquipmentSlot.HAND) {
            return;
        }

        Block block = event.getClickedBlock();
        if (block == null || block.getType() != Material.ENDER_CHEST) {
            return;
        }

        if (event.useInteractedBlock() == Event.Result.DENY) {
            return;
        }

        Player player = event.getPlayer();

        // Sneaking with an item places it, like vanilla.
        if (player.isSneaking() && (!player.getInventory().getItemInMainHand().isEmpty()
                || !player.getInventory().getItemInOffHand().isEmpty())) {
            return;
        }

        event.setCancelled(true);

        // Vanilla won't open an ender chest with a solid block on top.
        if (block.getState() instanceof EnderChest enderChest && enderChest.isBlocked()) {
            return;
        }

        manager.open(player, player, block);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        manager.handleClose(event.getPlayer(), event.getInventory());
    }

    // Save before the owner's data is written, and kick any staff viewers out.
    @EventHandler(priority = EventPriority.LOWEST)
    public void onQuit(PlayerQuitEvent event) {
        manager.closeFor(event.getPlayer().getUniqueId());
    }
}
