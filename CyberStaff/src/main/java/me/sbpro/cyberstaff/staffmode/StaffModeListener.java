package me.sbpro.cyberstaff.staffmode;

import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;

import java.util.Locale;
import java.util.Set;

/**
 * While in staff mode: no damage, hunger or mob targeting, flight stays on, and no building,
 * dropping, picking up or attacking (the staff mode inventory is thrown away when you leave).
 * Also makes other players' ender chests (CyberSurvival's /enderchest) need staff mode.
 */
public final class StaffModeListener implements Listener {

    private static final Set<String> ENDER_CHEST_COMMANDS = Set.of(
            "enderchest", "ec", "echest",
            "cybersurvival:enderchest", "cybersurvival:ec", "cybersurvival:echest");

    private final Plugin plugin;
    private final StaffModeManager staffMode;

    public StaffModeListener(Plugin plugin, StaffModeManager staffMode) {
        this.plugin = plugin;
        this.staffMode = staffMode;
    }

    private void blockIfActive(Player player, Cancellable event) {
        if (staffMode.isActive(player)) {
            event.setCancelled(true);
        }
    }

    // ------------------------------------------------------------ join / quit

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        staffMode.recover(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onQuit(PlayerQuitEvent event) {
        staffMode.disable(event.getPlayer(), false);
    }

    // ------------------------------------------------------------ protection

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player) {
            blockIfActive(player, event);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onHunger(FoodLevelChangeEvent event) {
        if (event.getEntity() instanceof Player player) {
            blockIfActive(player, event);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onTarget(EntityTargetLivingEntityEvent event) {
        if (event.getTarget() instanceof Player player) {
            blockIfActive(player, event);
        }
    }

    /** Keep flight when switching game mode (e.g. creative -> survival) in staff mode. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onGameModeChange(PlayerGameModeChangeEvent event) {
        Player player = event.getPlayer();
        if (staffMode.isActive(player)) {
            player.getServer().getScheduler().runTask(plugin, () -> {
                        if (staffMode.isActive(player)) {
                            player.setAllowFlight(true);
                        }
                    });
        }
    }

    /** Shouldn't happen (no damage), but /kill etc. must never drop staff mode items. */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDeath(PlayerDeathEvent event) {
        if (staffMode.isActive(event.getPlayer())) {
            event.getDrops().clear();
            event.setDroppedExp(0);
            event.setKeepLevel(true);
        }
    }

    // ------------------------------------------------------------ no survival actions

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        blockIfActive(event.getPlayer(), event);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        blockIfActive(event.getPlayer(), event);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        blockIfActive(event.getPlayer(), event);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player player) {
            blockIfActive(player, event);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onAttack(EntityDamageByEntityEvent event) {
        Player attacker = null;
        if (event.getDamager() instanceof Player player) {
            attacker = player;
        } else if (event.getDamager() instanceof Projectile projectile && projectile.getShooter() instanceof Player shooter) {
            attacker = shooter;
        }
        if (attacker != null) {
            blockIfActive(attacker, event);
        }
    }

    // ------------------------------------------------------------ other plugins' commands

    /** /enderchest <other player> needs staff mode (your own ender chest doesn't). */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        String[] words = event.getMessage().substring(1).trim().split("\\s+");
        if (words.length < 2 || !ENDER_CHEST_COMMANDS.contains(words[0].toLowerCase(Locale.ROOT))) {
            return;
        }
        Player player = event.getPlayer();
        if (words[1].equalsIgnoreCase(player.getName())) {
            return;
        }
        if (!staffMode.require(player)) {
            event.setCancelled(true);
        }
    }
}
