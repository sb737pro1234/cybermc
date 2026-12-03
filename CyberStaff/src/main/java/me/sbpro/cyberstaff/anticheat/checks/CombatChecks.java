package me.sbpro.cyberstaff.anticheat.checks;

import me.sbpro.cyberstaff.anticheat.AnticheatTracker;
import me.sbpro.cyberstaff.anticheat.CheckType;
import me.sbpro.cyberstaff.anticheat.FlagManager;
import me.sbpro.cyberstaff.anticheat.Physics;
import me.sbpro.cyberstaff.anticheat.PlayerData;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Reach, KillAura and AutoClicker. */
public final class CombatChecks implements Listener {

    /** Clicks kept for the consistency part of AutoClicker. */
    private static final int SAMPLE_SIZE = 20;

    private final AnticheatTracker tracker;
    private final FlagManager flags;

    public CombatChecks(AnticheatTracker tracker) {
        this.tracker = tracker;
        this.flags = tracker.flags();
    }

    /** Cancelled hits count too: a cheater hitting from 6 blocks in a PvP-off area is still cheating. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onAttack(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)
                || event.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK
                || tracker.exempt(player)) {
            return;
        }

        PlayerData data = tracker.data(player);
        Entity target = event.getEntity();
        int tick = AnticheatTracker.tick();

        click(player, data);
        reach(player, data, target);
        killAura(player, data, target, tick);

        data.lastAttackTick = tick;
        data.lastAttackedEntity = target.getEntityId();
    }

    /** Swinging at the air. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onSwing(PlayerInteractEvent event) {
        if (event.getAction() == Action.LEFT_CLICK_AIR && !tracker.exempt(event.getPlayer())) {
            click(event.getPlayer(), tracker.data(event.getPlayer()));
        }
    }

    // ================================================================
    //                              REACH
    // ================================================================

    private void reach(Player player, PlayerData data, Entity target) {
        Vector eye = player.getEyeLocation().toVector();
        BoundingBox box = target.getBoundingBox().expand(0.1);
        double distance = Physics.distance(eye, box);

        double reach = 3.0;
        AttributeInstance attribute = player.getAttribute(Attribute.ENTITY_INTERACTION_RANGE);
        if (attribute != null) {
            reach = attribute.getValue();
        }
        if (player.getGameMode() == org.bukkit.GameMode.CREATIVE) {
            reach += 2.0; // vanilla creative bonus
        }
        // Lag: the target has moved on the server since the attacker saw it.
        double max = reach + tracker.config().reachLeeway() + Math.min(player.getPing(), 300) * 0.002;

        if (distance > max) {
            if (data.addBuffer(CheckType.REACH, 1) >= 3) {
                flags.flag(player, CheckType.REACH, String.format("hit %s from %.2f blocks (max %.2f)",
                        target.getName(), distance, max));
                data.setBuffer(CheckType.REACH, 1.5);
            }
        } else {
            data.addBuffer(CheckType.REACH, -0.05);
        }
    }

    // ================================================================
    //                            KILLAURA
    // ================================================================

    private void killAura(Player player, PlayerData data, Entity target, int tick) {

        // Two different entities hit in the same tick (not a sweep attack).
        if (data.lastAttackTick == tick && data.lastAttackedEntity != target.getEntityId()) {
            if (data.addBuffer(CheckType.KILL_AURA, 2) >= 4) {
                flags.flag(player, CheckType.KILL_AURA, "hit several entities in one tick");
                data.setBuffer(CheckType.KILL_AURA, 1);
            }
            return;
        }

        // Not looking at what was hit: the look direction must pass through (a bit around) its hitbox.
        Vector eye = player.getEyeLocation().toVector();
        BoundingBox box = target.getBoundingBox();
        if (Physics.distance(eye, box) < 1.0) {
            return; // too close to judge
        }

        double grow = 0.5 + Math.min(player.getPing(), 300) * 0.002;
        Vector direction = player.getEyeLocation().getDirection();
        boolean lookingAt = box.clone().expand(grow).rayTrace(eye, direction, 8) != null;

        if (!lookingAt) {
            if (data.addBuffer(CheckType.KILL_AURA, 1) >= 5) {
                Vector toTarget = box.getCenter().subtract(eye);
                double angle = Math.toDegrees(direction.angle(toTarget));
                flags.flag(player, CheckType.KILL_AURA, String.format("hit %s while looking %.0f° away",
                        target.getName(), angle));
                data.setBuffer(CheckType.KILL_AURA, 2);
            }
        } else {
            data.addBuffer(CheckType.KILL_AURA, -0.25);
        }
    }

    // ================================================================
    //                           AUTOCLICKER
    // ================================================================

    private void click(Player player, PlayerData data) {
        long now = System.currentTimeMillis();
        data.clicks.addLast(now);
        while (data.clicks.size() > 60) {
            data.clicks.removeFirst();
        }

        // Clicks in the last second
        int cps = 0;
        for (long time : data.clicks) {
            if (now - time <= 1000) {
                cps++;
            }
        }

        int maxCps = tracker.config().maxCps();
        if (cps > maxCps) {
            if (data.addBuffer(CheckType.AUTO_CLICKER, 0.25) >= 5) {
                flags.flag(player, CheckType.AUTO_CLICKER, cps + " clicks per second (max " + maxCps + ")");
                data.setBuffer(CheckType.AUTO_CLICKER, 0);
            }
            return;
        }

        // Robot-like consistency: 20 fast clicks with almost no variation in timing.
        if (++data.clicksSinceCheck >= SAMPLE_SIZE && data.clicks.size() > SAMPLE_SIZE) {
            data.clicksSinceCheck = 0;
            List<Long> intervals = new ArrayList<>();
            Iterator<Long> iterator = data.clicks.descendingIterator();
            long previous = iterator.next();
            while (iterator.hasNext() && intervals.size() < SAMPLE_SIZE) {
                long time = iterator.next();
                intervals.add(previous - time);
                previous = time;
            }

            double mean = intervals.stream().mapToLong(Long::longValue).average().orElse(0);
            double variance = intervals.stream().mapToDouble(i -> (i - mean) * (i - mean)).average().orElse(0);
            double deviation = Math.sqrt(variance);

            if (mean < 125 && deviation < 5) {
                if (data.addBuffer(CheckType.AUTO_CLICKER, 2) >= 5) {
                    flags.flag(player, CheckType.AUTO_CLICKER, String.format(
                            "%.1f cps with only %.1fms variation", 1000 / mean, deviation));
                    data.setBuffer(CheckType.AUTO_CLICKER, 0);
                }
            }
        }
    }
}
