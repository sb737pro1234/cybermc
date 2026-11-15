package me.sbpro.cyberstaff.vanish;

import me.sbpro.cyberstaff.Messages;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Container;
import org.bukkit.block.Lidded;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockReceiveGameEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;

public final class VanishListener implements Listener {

    private final VanishManager vanish;

    public VanishListener(VanishManager vanish) {
        this.vanish = vanish;
    }

    // ------------------------------------------------------ JOIN / QUIT

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        vanish.applyTo(event.getPlayer());
    }

    /*
     * MONITOR so this runs after Cyber sets its custom [-] message,
     * otherwise a vanished player leaving would show a quit message.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        if (vanish.isVanished(player)) {
            event.quitMessage(null);
            vanish.handleQuit(player);
        }
    }

    // ------------------------------------------- MESSAGES THAT REVEAL YOU

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent event) {
        if (vanish.isVanished(event.getEntity())) {
            event.deathMessage(null);
        }
    }

    @EventHandler
    public void onAdvancement(PlayerAdvancementDoneEvent event) {
        if (vanish.isVanished(event.getPlayer())) {
            event.message(null);
        }
    }

    // ------------------------------------------------------------- RULES

    // pickup
    @EventHandler(ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player player && vanish.blocks(player, VanishRule.PICKUP)) {
            event.setCancelled(true);
        }
    }

    // pickup (arrows / tridents)
    @EventHandler(ignoreCancelled = true)
    public void onPickupArrow(PlayerPickupArrowEvent event) {
        if (vanish.blocks(event.getPlayer(), VanishRule.PICKUP)) {
            event.setCancelled(true);
        }
    }

    // damage
    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player && vanish.blocks(player, VanishRule.DAMAGE)) {
            event.setCancelled(true);
        }
    }

    // mobs
    @EventHandler(ignoreCancelled = true)
    public void onTarget(EntityTargetLivingEntityEvent event) {
        if (event.getTarget() instanceof Player player && vanish.blocks(player, VanishRule.MOBS)) {
            event.setCancelled(true);
        }
    }

    // interact (sculk sensors / shriekers would also give you away)
    @EventHandler(ignoreCancelled = true)
    public void onGameEvent(BlockReceiveGameEvent event) {
        if (event.getEntity() instanceof Player player && vanish.blocks(player, VanishRule.INTERACT)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();

        if (!vanish.isVanished(player)) {
            return;
        }

        // interact: pressure plates, tripwires, farmland, turtle eggs
        if (event.getAction() == Action.PHYSICAL) {
            if (vanish.blocks(player, VanishRule.INTERACT)) {
                event.setCancelled(true);
            }
            return;
        }

        // silentchests: sneak to open normally
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK
                || event.getHand() != EquipmentSlot.HAND
                || player.isSneaking()
                || !vanish.rule(player, VanishRule.SILENT_CONTAINERS)) {
            return;
        }

        Block block = event.getClickedBlock();
        if (block == null) {
            return;
        }

        if (block.getType() == Material.ENDER_CHEST) {
            // Your own ender chest: open it directly, no lid animation.
            event.setCancelled(true);
            player.openInventory(player.getEnderChest());
            return;
        }

        BlockState state = block.getState();
        if (!(state instanceof Container container) || !(state instanceof Lidded)) {
            return; // furnaces, hoppers etc. have no animation
        }

        event.setCancelled(true);

        Inventory real = container.getInventory();
        SilentContainerHolder holder = new SilentContainerHolder();
        Inventory copy = Bukkit.createInventory(holder, real.getSize(), Messages.SILENT_CONTAINER_TITLE);
        holder.setInventory(copy);
        copy.setContents(real.getContents());

        player.openInventory(copy);
        player.sendMessage(Messages.SILENT_CONTAINER_OPENED);
    }

    // Silent view is read only.
    @EventHandler
    public void onSilentClick(InventoryClickEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof SilentContainerHolder) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onSilentDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof SilentContainerHolder) {
            event.setCancelled(true);
        }
    }
}
