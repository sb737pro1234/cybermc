package me.sbpro.cyberprotect.listeners;

import io.papermc.paper.datacomponent.DataComponentTypes;
import me.sbpro.cyberprotect.CyberProtect;
import me.sbpro.cyberprotect.Messages;
import me.sbpro.cyberprotect.region.RegionFlag;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Door;
import org.bukkit.block.data.type.TrapDoor;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.weather.WeatherChangeEvent;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Applies the region flags from regions.yml. Players with cyber.builder bypass every player check;
 * world events (explosions, burning, weather, mob spawns) are never bypassed.
 * Every handler runs at HIGHEST and skips already-cancelled events.
 */
public class SpawnProtectionListener implements Listener {

    private static final long WARNING_COOLDOWN = 3000L;

    private final CyberProtect plugin;
    private final Map<UUID, Long> warningCooldowns = new HashMap<>();

    public SpawnProtectionListener(CyberProtect plugin) {
        this.plugin = plugin;
    }

    // ==========================================
    // Helpers
    // ==========================================

    private boolean isAdmin(Player player) {
        return player.hasPermission("cyber.builder");
    }

    private boolean denied(Location location, RegionFlag flag) {
        return !plugin.getRegionManager().isAllowed(location, flag);
    }

    /**
     * Cancels a player's action if the flag denies it at the location, warning them
     * (rate limited) when a warning is given. Admins are never stopped.
     *
     * @param warning message to send, or null to cancel silently
     */
    private void protect(Cancellable event, Player player, Location location, RegionFlag flag, Component warning) {
        if (isAdmin(player) || !denied(location, flag)) {
            return;
        }
        event.setCancelled(true);
        if (warning != null) {
            sendWarning(player, warning);
        }
    }

    private void sendWarning(Player player, Component message) {
        long now = System.currentTimeMillis();
        Long lastWarning = warningCooldowns.get(player.getUniqueId());
        if (lastWarning != null && now - lastWarning < WARNING_COOLDOWN) {
            return;
        }
        warningCooldowns.put(player.getUniqueId(), now);
        player.sendMessage(message);
    }

    private static boolean isEmpty(ItemStack item) {
        return item == null || item.isEmpty();
    }

    private static boolean isConsumable(ItemStack item) {
        return !isEmpty(item) && item.hasData(DataComponentTypes.CONSUMABLE);
    }

    private static boolean isSpawnEgg(ItemStack item) {
        return !isEmpty(item) && item.getType().name().endsWith("_SPAWN_EGG");
    }

    // ==========================================
    // Blocks
    // ==========================================

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        protect(event, event.getPlayer(), event.getBlock().getLocation(), RegionFlag.BLOCK_BREAK, Messages.BLOCK_BREAK);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        protect(event, event.getPlayer(), event.getBlock().getLocation(), RegionFlag.BLOCK_PLACE, Messages.BLOCK_PLACE);
    }

    // ==========================================
    // Right-click interaction
    // ==========================================

    /**
     * Right clicks, checked in this order (the first match decides, so each has its own flag):
     * wind charge (player's location) -> door -> trapdoor -> any other block -> held item (player's location).
     * Consumables and spawn eggs are left to the eat / mob spawn flags.
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (isAdmin(player)) {
            return;
        }

        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        ItemStack item = event.getItem();
        Block block = event.getClickedBlock();

        if (item != null && item.getType() == Material.WIND_CHARGE) {
            protect(event, player, player.getLocation(), RegionFlag.WINDCHARGES, Messages.WINDCHARGES);
            return;
        }

        if (block != null && block.getBlockData() instanceof Door) {
            protect(event, player, block.getLocation(), RegionFlag.DOORS, Messages.DOORS);
            return;
        }

        if (block != null && block.getBlockData() instanceof TrapDoor) {
            protect(event, player, block.getLocation(), RegionFlag.TRAPDOORS, Messages.TRAPDOORS);
            return;
        }

        if (block != null && denied(block.getLocation(), RegionFlag.BLOCK_INTERACT)) {
            event.setCancelled(true);
            // Empty-hand block clicks are cancelled silently.
            if (!isEmpty(item)) {
                sendWarning(player, Messages.BLOCK_INTERACT);
            }
            return;
        }

        if (isEmpty(item) || isConsumable(item) || isSpawnEgg(item)) {
            return;
        }
        protect(event, player, player.getLocation(), RegionFlag.ITEM_INTERACT, Messages.ITEM_INTERACT);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerConsume(PlayerItemConsumeEvent event) {
        Player player = event.getPlayer();
        protect(event, player, player.getLocation(), RegionFlag.EAT, Messages.EAT);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerInteractEntity(PlayerInteractEntityEvent event) {
        Player player = event.getPlayer();
        protect(event, player, player.getLocation(), RegionFlag.ENTITY_INTERACT, Messages.ENTITY_INTERACT);
    }

    // ==========================================
    // Damage and hunger
    // ==========================================

    /** PvP (melee or projectile): checked at the victim, the attacker gets the warning. */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) {
            return;
        }

        Player attacker = null;
        if (event.getDamager() instanceof Player player) {
            attacker = player;
        } else if (event.getDamager() instanceof Projectile projectile
                && projectile.getShooter() instanceof Player player) {
            attacker = player;
        }

        if (attacker != null) {
            protect(event, attacker, victim.getLocation(), RegionFlag.PVP, Messages.PVP);
        }
    }

    /** Environmental damage to players (silent). */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        RegionFlag flag = getDamageFlag(event.getCause());
        if (flag != null) {
            protect(event, player, player.getLocation(), flag, null);
        }
    }

    private RegionFlag getDamageFlag(EntityDamageEvent.DamageCause cause) {
        return switch (cause) {
            case FALL -> RegionFlag.FALL_DAMAGE;
            case FIRE, FIRE_TICK -> RegionFlag.FIRE_DAMAGE;
            case LAVA -> RegionFlag.LAVA_DAMAGE;
            case DROWNING -> RegionFlag.DROWNING;
            case SUFFOCATION -> RegionFlag.SUFFOCATION;
            case VOID -> RegionFlag.VOID_DAMAGE;
            case PROJECTILE -> RegionFlag.PROJECTILE_DAMAGE;
            default -> null;
        };
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onFoodLevelChange(FoodLevelChangeEvent event) {
        if (event.getEntity() instanceof Player player) {
            protect(event, player, player.getLocation(), RegionFlag.HUNGER, null);
        }
    }

    // ==========================================
    // Items
    // ==========================================

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerDropItem(PlayerDropItemEvent event) {
        Player player = event.getPlayer();
        protect(event, player, player.getLocation(), RegionFlag.ITEM_DROP, Messages.ITEM_DROP);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onItemPickup(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player player) {
            protect(event, player, player.getLocation(), RegionFlag.ITEM_PICKUP, Messages.ITEM_PICKUP);
        }
    }

    // ==========================================
    // World (no bypass)
    // ==========================================

    /** Explosions still happen, they just break no blocks. */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        if (denied(event.getLocation(), RegionFlag.EXPLOSIONS)) {
            event.blockList().clear();
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        if (denied(event.getBlock().getLocation(), RegionFlag.EXPLOSIONS)) {
            event.blockList().clear();
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockBurn(BlockBurnEvent event) {
        if (denied(event.getBlock().getLocation(), RegionFlag.BLOCK_BURN)) {
            event.setCancelled(true);
        }
    }

    /** Weather is checked at the world's spawn point. */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onWeatherChange(WeatherChangeEvent event) {
        if (denied(event.getWorld().getSpawnLocation(), RegionFlag.WEATHER)) {
            event.setCancelled(true);
        }
    }

    /** SPAWNER_EGG = spawn egg, COMMAND = /summon etc., everything else counts as natural. */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCreatureSpawn(CreatureSpawnEvent event) {
        RegionFlag flag = switch (event.getSpawnReason()) {
            case SPAWNER_EGG -> RegionFlag.MOB_SPAWN_EGG;
            case COMMAND -> RegionFlag.MOB_SPAWN_COMMAND;
            default -> RegionFlag.MOB_SPAWN_NATURAL;
        };
        if (denied(event.getLocation(), flag)) {
            event.setCancelled(true);
        }
    }
}
