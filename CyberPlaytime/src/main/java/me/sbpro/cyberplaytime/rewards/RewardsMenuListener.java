package me.sbpro.cyberplaytime.rewards;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

import me.sbpro.cyberplaytime.Rewards;

public final class RewardsMenuListener implements Listener {

    private final RewardClaimer claimer;

    public RewardsMenuListener(RewardClaimer claimer) {
        this.claimer = claimer;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder(false) instanceof RewardsMenuHolder menu)) return;

        // Nothing in the menu (or your own inventory while it's open) can be moved
        event.setCancelled(true);
        if (event.getClickedInventory() != event.getInventory()) return;
        if (!(event.getWhoClicked() instanceof Player player)) return;

        Milestone milestone = Rewards.bySlot(event.getSlot());
        if (milestone == null) return;

        claimer.claim(player, milestone);
        menu.render();
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder(false) instanceof RewardsMenuHolder) {
            event.setCancelled(true);
        }
    }
}
