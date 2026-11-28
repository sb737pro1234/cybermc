package me.sbpro.cyberprofiles.friends;

import me.sbpro.cyberprofiles.Messages;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

/**
 * Stops friends hurting each other (melee and projectiles) when either of them
 * has Friendly Fire turned off.
 */
public final class FriendlyFireListener implements Listener {

    private final FriendManager friendManager;
    private final FriendSettingsManager settings;

    public FriendlyFireListener(FriendManager friendManager, FriendSettingsManager settings) {
        this.friendManager = friendManager;
        this.settings = settings;
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {

        if (!(event.getEntity() instanceof Player victim)) {
            return;
        }

        Player attacker = attackerOf(event.getDamager());

        if (attacker == null || attacker.equals(victim)) {
            return;
        }

        if (!friendManager.areFriends(attacker.getUniqueId(), victim.getUniqueId())) {
            return;
        }

        boolean attackerAllows = settings.isEnabled(attacker.getUniqueId(), FriendSettingsManager.FriendSetting.FRIENDLY_FIRE);
        boolean victimAllows = settings.isEnabled(victim.getUniqueId(), FriendSettingsManager.FriendSetting.FRIENDLY_FIRE);

        if (attackerAllows && victimAllows) {
            return;
        }

        event.setCancelled(true);
        attacker.sendActionBar(attackerAllows
                ? Messages.friendlyFireOffFor(victim.getName())
                : Messages.FRIENDLY_FIRE_OFF_YOURS);
    }

    private static Player attackerOf(Entity damager) {
        if (damager instanceof Player player) {
            return player;
        }
        if (damager instanceof Projectile projectile && projectile.getShooter() instanceof Player shooter) {
            return shooter;
        }
        return null;
    }
}
