package me.sbpro.cyberstaff.vanish;

import me.sbpro.cyberstaff.Messages;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.TileState;
import org.bukkit.block.data.BlockData;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockMultiPlaceEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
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

    private final Plugin plugin;
    private final VanishManager vanish;

    public VanishListener(Plugin plugin, VanishManager vanish) {
        this.plugin = plugin;
        this.vanish = vanish;
    }

    // ------------------------------------------------------------ ENTITIES

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onHitEntity(org.bukkit.event.entity.EntityDamageByEntityEvent event) {
        Player attacker = null;
        if (event.getDamager() instanceof Player player) {
            attacker = player;
        } else if (event.getDamager() instanceof org.bukkit.entity.Projectile projectile
                && projectile.getShooter() instanceof Player shooter) {
            attacker = shooter;
        }
        if (attacker != null && vanish.blocks(attacker, VanishRule.ENTITIES)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onUseEntity(PlayerInteractEntityEvent event) {
        if (vanish.blocks(event.getPlayer(), VanishRule.ENTITIES)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onArmorStand(PlayerArmorStandManipulateEvent event) {
        if (vanish.blocks(event.getPlayer(), VanishRule.ENTITIES)) {
            event.setCancelled(true);
        }
    }

    /** Breaking item frames / paintings. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onHangingBreak(org.bukkit.event.hanging.HangingBreakByEntityEvent event) {
        if (event.getRemover() instanceof Player player && vanish.blocks(player, VanishRule.ENTITIES)) {
            event.setCancelled(true);
        }
    }

    // ------------------------------------------------------------ BUILD

    /*
     * Place & Break on: the server would show the break particles and play the place/break sounds
     * to everyone nearby, so the event is cancelled and the block changed directly instead.
     * Place & Break off: vanished staff can't build at all.
     */

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (!vanish.isVanished(player)) {
            return;
        }
        event.setCancelled(true);
        if (!vanish.rule(player, VanishRule.BUILD)) {
            player.sendActionBar(Messages.VANISH_BUILD_OFF);
            return;
        }

        Block block = event.getBlock();
        if (player.getGameMode() == GameMode.CREATIVE) {
            // Creative: no block drop, but a container's items still come out.
            if (block.getState() instanceof Container container) {
                for (ItemStack item : container.getInventory().getContents()) {
                    if (item != null && !item.getType().isAir()) {
                        block.getWorld().dropItemNaturally(block.getLocation().add(0.5, 0.5, 0.5), item);
                    }
                }
                container.getInventory().clear();
            }
            block.setType(Material.AIR);
        } else {
            block.breakNaturally(player.getInventory().getItemInMainHand(), false, true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        if (!vanish.isVanished(player)) {
            return;
        }
        if (!vanish.rule(player, VanishRule.BUILD)) {
            event.setCancelled(true);
            player.sendActionBar(Messages.VANISH_BUILD_OFF);
            return;
        }

        // Beds, doors and blocks that hold data (chests, shulkers, signs...) place normally so nothing is lost.
        Block placed = event.getBlockPlaced();
        if (event instanceof BlockMultiPlaceEvent || placed.getState() instanceof TileState) {
            return;
        }

        BlockData data = placed.getBlockData().clone();
        EquipmentSlot hand = event.getHand();
        Material type = event.getItemInHand().getType();
        event.setCancelled(true);

        // The cancelled place is undone after this event, so set the block next tick.
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!player.isOnline() || !(placed.getType().isAir() || placed.isReplaceable())) {
                return;
            }
            if (player.getGameMode() != GameMode.CREATIVE) {
                ItemStack item = player.getInventory().getItem(hand);
                if (item == null || item.getType() != type) {
                    return;
                }
                item.setAmount(item.getAmount() - 1);
            }
            placed.setBlockData(data, true);
        });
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
            // CyberSurvival has its own (bigger) ender chest, and opens it silently for vanished players.
            if (Bukkit.getPluginManager().isPluginEnabled("CyberSurvival")) {
                return;
            }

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
