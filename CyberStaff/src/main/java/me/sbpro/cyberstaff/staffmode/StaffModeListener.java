package me.sbpro.cyberstaff.staffmode;

import me.sbpro.cyberstaff.players.PlayersMenus;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.plugin.Plugin;

import java.util.Locale;
import java.util.Set;

/**
 * While in staff mode: no damage, hunger or mob targeting, flight stays on, and no
 * dropping, picking up or attacking (the staff mode inventory is thrown away when you leave).
 * Right-clicking a player opens their manage menu.
 * Also makes other players' ender chests (CyberSurvival's /enderchest) need staff mode.
 */
public final class StaffModeListener implements Listener {

    private static final Set<String> ENDER_CHEST_COMMANDS = Set.of(
            "enderchest", "ec", "echest",
            "cybersurvival:enderchest", "cybersurvival:ec", "cybersurvival:echest");

    private final Plugin plugin;
    private final StaffModeManager staffMode;
    private final PlayersMenus playersMenus;

    public StaffModeListener(Plugin plugin, StaffModeManager staffMode, PlayersMenus playersMenus) {
        this.plugin = plugin;
        this.staffMode = staffMode;
        this.playersMenus = playersMenus;
    }

    private void blockIfActive(Player player, Cancellable event) {
        if (staffMode.isActive(player)) {
            event.setCancelled(true);
        }
    }

    // ------------------------------------------------------------ join / quit

    /**
     * Left while in staff mode -> back in staff mode, vanished straight away.
     * MONITOR so this runs after Cyber sets its [+] message, which is hidden (they're vanished).
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (staffMode.hasSavedState(player.getUniqueId())) {
            event.joinMessage(null);
            staffMode.resume(player, true);
        }
    }

    /** Leaving keeps staff mode (it carries on when they join again). */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        staffMode.handleQuit(event.getPlayer());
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

    // Building is allowed: staff mode vanishes you, and vanish's Place & Break setting decides.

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

    // Hitting/using entities: staff mode vanishes you, and vanish's Hit & Use Entities setting decides.

    /**
     * Right-clicking a player in staff mode opens their manage menu (like /inspect).
     * Not ignoreCancelled: vanish (turned on by staff mode) may have already cancelled the click.
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onInspect(PlayerInteractEntityEvent event) {
        Player viewer = event.getPlayer();
        if (event.getHand() != EquipmentSlot.HAND
                || !(event.getRightClicked() instanceof Player target)
                || target.hasMetadata("NPC")
                || !staffMode.isActive(viewer)
                || !viewer.hasPermission(PlayersMenus.PERMISSION)) {
            return;
        }

        event.setCancelled(true);
        playersMenus.openPlayer(viewer, target.getUniqueId(), target.getName());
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
