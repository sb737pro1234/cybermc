package me.sbpro.cyberstaff.anticheat;

import me.sbpro.cyberstaff.freeze.FreezeManager;
import me.sbpro.cyberstaff.staffmode.StaffModeManager;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.*;
import org.bukkit.potion.PotionEffectType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Keeps a {@link PlayerData} per online player, and decides when a player shouldn't be checked:
 * spectator, staff mode, frozen, bypass permission, just joined/teleported/knocked back, lag...
 */
public final class AnticheatTracker implements Listener {

    public static final String PERMISSION_BYPASS = "cyber.anticheat.bypass";

    private final AnticheatConfig config;
    private final FlagManager flags;
    private final StaffModeManager staffMode;
    private final FreezeManager freeze;

    private final Map<UUID, PlayerData> data = new HashMap<>();

    public AnticheatTracker(AnticheatConfig config, FlagManager flags, StaffModeManager staffMode, FreezeManager freeze) {
        this.config = config;
        this.flags = flags;
        this.staffMode = staffMode;
        this.freeze = freeze;
    }

    public AnticheatConfig config() {
        return config;
    }

    public FlagManager flags() {
        return flags;
    }

    public PlayerData data(Player player) {
        return data.computeIfAbsent(player.getUniqueId(), ignored -> {
            PlayerData fresh = new PlayerData();
            fresh.joinTick = tick();
            return fresh;
        });
    }

    public static int tick() {
        return Bukkit.getCurrentTick();
    }

    // ================================================================
    //                           EXEMPTIONS
    // ================================================================

    /**
     * Never checked at all right now. Creative and op are still checked (creative flying is
     * skipped by movementExempt since flight is allowed, and reach checks add creative's extra reach).
     */
    public boolean exempt(Player player) {
        GameMode mode = player.getGameMode();
        return mode == GameMode.SPECTATOR
                || player.isDead()
                || player.hasPermission(PERMISSION_BYPASS)
                || staffMode.isActive(player)
                || freeze.isFrozen(player)
                || tick() - data(player).joinTick < 60;
    }

    /** Movement checks also skip flying, elytra, vehicles, knockback, teleports and server lag. */
    public boolean movementExempt(Player player, PlayerData playerData) {
        int now = tick();
        if (player.isGliding() || player.isRiptiding()) {
            playerData.glideTick = now;
        }
        return exempt(player)
                || player.getAllowFlight()
                || player.isFlying()
                || player.isInsideVehicle()
                || player.hasPotionEffect(PotionEffectType.LEVITATION)
                || now - playerData.teleportTick < 40
                || now < playerData.velocityUntilTick
                || now - playerData.glideTick < 40
                || Bukkit.getTPS()[0] < config.minTps();
    }

    // ================================================================
    //                            TRACKING
    // ================================================================

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        data.remove(event.getPlayer().getUniqueId());
        data(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        data.remove(event.getPlayer().getUniqueId());
        flags.forget(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        resetMovement(event.getPlayer());
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        resetMovement(event.getPlayer());
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        resetMovement(event.getPlayer());
    }

    @EventHandler
    public void onGameModeChange(PlayerGameModeChangeEvent event) {
        resetMovement(event.getPlayer());
    }

    @EventHandler
    public void onToggleFlight(PlayerToggleFlightEvent event) {
        resetMovement(event.getPlayer());
    }

    /** Knockback, explosions, wind charges, plugins launching players... */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onVelocity(PlayerVelocityEvent event) {
        PlayerData playerData = data(event.getPlayer());
        int ticks = 20 + (int) Math.min(200, event.getVelocity().length() * 40);
        playerData.velocityUntilTick = Math.max(playerData.velocityUntilTick, tick() + ticks);
        playerData.groundY = Double.NaN;
    }

    private void resetMovement(Player player) {
        PlayerData playerData = data(player);
        playerData.teleportTick = tick();
        playerData.groundY = Double.NaN;
        playerData.airTicks = 0;
        playerData.lastMoveInAir = false;
        playerData.waterWalkTicks = 0;
    }
}
