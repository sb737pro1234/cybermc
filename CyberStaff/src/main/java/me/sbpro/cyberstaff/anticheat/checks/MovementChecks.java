package me.sbpro.cyberstaff.anticheat.checks;

import me.sbpro.cyberstaff.anticheat.AnticheatTracker;
import me.sbpro.cyberstaff.anticheat.CheckType;
import me.sbpro.cyberstaff.anticheat.FlagManager;
import me.sbpro.cyberstaff.anticheat.Physics;
import me.sbpro.cyberstaff.anticheat.PlayerData;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * Speed, Fly, NoFall, Step, Spider, Jesus and Timer.
 *
 * Every check uses a buffer: a suspicious move adds to it, a normal move slowly lowers it,
 * and the player is only flagged when it passes a limit. One laggy move never flags anyone.
 */
public final class MovementChecks implements Listener {

    private static final double GRAVITY = 0.08;
    private static final double DRAG = 0.98;

    private final AnticheatTracker tracker;
    private final FlagManager flags;

    public MovementChecks(AnticheatTracker tracker) {
        this.tracker = tracker;
        this.flags = tracker.flags();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        PlayerData data = tracker.data(player);

        timer(player, data);

        if (!event.hasChangedPosition()) {
            return;
        }

        Location from = event.getFrom();
        Location to = event.getTo();
        int tick = AnticheatTracker.tick();

        boolean ground = Physics.onGround(to);
        boolean liquid = Physics.inLiquid(to) || Physics.inLiquid(from);
        if (liquid) {
            data.liquidTick = AnticheatTracker.tick();
        }
        boolean climbing = Physics.climbing(to) || Physics.climbing(from);
        if (Physics.complex(to) || Physics.complex(from)) {
            data.complexTick = tick;
            data.bounceTick = tick;
        }
        if (ground && tick - data.complexTick > 5) {
            data.bounceTick = -1000; // landed normally: slime/bed bounce is over
        }

        double dy = to.getY() - from.getY();
        double dx = to.getX() - from.getX();
        double dz = to.getZ() - from.getZ();
        double horizontal = Math.sqrt(dx * dx + dz * dz);

        boolean exempt = tracker.movementExempt(player, data);
        boolean recentComplex = tick - data.complexTick < 20;
        boolean bouncing = tick - data.bounceTick < 200;

        if (!exempt && !liquid) {
            speed(player, data, from, to, ground, horizontal, recentComplex);
            if (!climbing && !recentComplex) {
                fly(player, data, ground, dy);
                noFall(player, data, from, ground, dy);
                jesus(player, data, to, ground, dy, horizontal);
            }
            step(player, data, ground, dy, bouncing);
            spider(player, data, to, ground, climbing, bouncing, dy);
        }

        // Remember this move for the next one.
        if (ground || liquid || climbing || exempt || recentComplex) {
            data.groundY = to.getY();
        } else if (Double.isNaN(data.groundY)) {
            data.groundY = from.getY();
        }
        data.airTicks = ground || liquid || climbing ? 0 : data.airTicks + 1;
        data.lastMoveInAir = !ground && !liquid && !climbing && !exempt;
        data.wasOnGround = ground;
        data.lastDeltaY = dy;
    }

    // ================================================================
    //                              SPEED
    // ================================================================

    private void speed(Player player, PlayerData data, Location from, Location to,
                       boolean ground, double horizontal, boolean recentComplex) {

        // Walking ~0.22, sprinting ~0.28, the tick a sprint-jump starts ~0.6
        double limit = ground && data.wasOnGround ? 0.36 : 0.63;

        AttributeInstance movement = player.getAttribute(Attribute.MOVEMENT_SPEED);
        if (movement != null) {
            limit *= Math.max(1.0, movement.getValue() / 0.1); // includes Speed potions
        }
        limit *= Math.max(1.0, player.getWalkSpeed() / 0.2);

        if (Physics.ceilingAbove(to) || Physics.ceilingAbove(from)) {
            limit += 0.35;
        }
        if (Physics.onIce(to) || Physics.onIce(from)) {
            limit *= 2.3;
        }
        if (recentComplex) {
            limit *= 1.5; // soul speed, slime launches...
        }

        if (horizontal > limit) {
            if (data.addBuffer(CheckType.SPEED, 1) >= 5) {
                flags.flag(player, CheckType.SPEED, String.format("%.2f blocks/tick (max %.2f)", horizontal, limit));
                data.setBuffer(CheckType.SPEED, 2);
            }
        } else {
            data.addBuffer(CheckType.SPEED, -0.15);
        }
    }

    // ================================================================
    //                               FLY
    // ================================================================

    /** In the air, each tick's Y movement must follow gravity: (last - 0.08) * 0.98. */
    private void fly(Player player, PlayerData data, boolean ground, double dy) {
        if (ground || !data.lastMoveInAir || data.airTicks < 2
                || player.hasPotionEffect(PotionEffectType.SLOW_FALLING)) {
            return;
        }

        double expected = (data.lastDeltaY - GRAVITY) * DRAG;
        double difference = dy - expected;

        if (difference > 0.1) {
            if (data.addBuffer(CheckType.FLY, 1) >= 5) {
                flags.flag(player, CheckType.FLY, String.format("Y %.3f, expected %.3f", dy, expected));
                data.setBuffer(CheckType.FLY, 2);
            }
        } else {
            data.addBuffer(CheckType.FLY, -0.25);
        }
    }

    // ================================================================
    //                              NOFALL
    // ================================================================

    /** The client says it's on the ground, but there is nothing under it and it's falling. */
    private void noFall(Player player, PlayerData data, Location from, boolean ground, double dy) {
        if (player.isOnGround() && !ground && !Physics.onGround(from) && dy < -0.1) {
            if (data.addBuffer(CheckType.NO_FALL, 1) >= 4) {
                flags.flag(player, CheckType.NO_FALL, String.format("on ground while falling (Y %.2f)", dy));
                data.setBuffer(CheckType.NO_FALL, 1);
            }
        } else {
            data.addBuffer(CheckType.NO_FALL, -0.2);
        }
    }

    // ================================================================
    //                               STEP
    // ================================================================

    /** Going straight up more than a step (0.6) while staying on the ground. */
    private void step(Player player, PlayerData data, boolean ground, double dy, boolean bouncing) {
        if (!ground || !data.wasOnGround || bouncing) {
            return;
        }
        double stepHeight = 0.6;
        AttributeInstance attribute = player.getAttribute(Attribute.STEP_HEIGHT);
        if (attribute != null) {
            stepHeight = attribute.getValue();
        }

        if (dy > stepHeight + 0.05) {
            if (data.addBuffer(CheckType.STEP, 1) >= 2) {
                flags.flag(player, CheckType.STEP, String.format("stepped up %.2f blocks (max %.2f)", dy, stepHeight));
                data.setBuffer(CheckType.STEP, 0);
            }
        } else {
            data.addBuffer(CheckType.STEP, -0.05);
        }
    }

    // ================================================================
    //                              SPIDER
    // ================================================================

    /**
     * Wall climbing / high jump. A normal jump only rises for ~6 ticks; climbing keeps rising.
     * Flags when the player keeps going up for longer than any jump can, or ends up far higher above
     * their last ground than a jump reaches. (Only height was checked before, which wrongly flagged
     * jumping out of water or off block edges.)
     */
    private void spider(Player player, PlayerData data, Location to, boolean ground, boolean climbing,
                        boolean bouncing, double dy) {
        int tick = AnticheatTracker.tick();
        if (ground || climbing || bouncing || dy <= 0 || tick - data.liquidTick < 20) {
            data.risingTicks = 0;
            return;
        }
        data.risingTicks++;

        int jumpLevel = 0;
        PotionEffect jump = player.getPotionEffect(PotionEffectType.JUMP_BOOST);
        if (jump != null) {
            jumpLevel = jump.getAmplifier() + 1;
        }
        int maxRise = 8 + 2 * jumpLevel;
        double maxHeight = 2.2 + 0.75 * jumpLevel;
        double height = Double.isNaN(data.groundY) ? 0 : to.getY() - data.groundY;

        String reason = null;
        if (data.risingTicks > maxRise) {
            reason = String.format("rose for %d ticks in a row (max %d)", data.risingTicks, maxRise);
        } else if (height > maxHeight) {
            reason = String.format("%.2f blocks above ground (max %.2f)", height, maxHeight);
        }

        if (reason != null) {
            if (data.addBuffer(CheckType.SPIDER, 1) >= 3) {
                flags.flag(player, CheckType.SPIDER, reason);
                data.setBuffer(CheckType.SPIDER, 1);
            }
        } else {
            data.addBuffer(CheckType.SPIDER, -0.1);
        }
    }

    // ================================================================
    //                              JESUS
    // ================================================================

    /** Moving along on top of water/lava without sinking. */
    private void jesus(Player player, PlayerData data, Location to, boolean ground, double dy, double horizontal) {
        if (!ground && Physics.liquidBelow(to) && Math.abs(dy) < 0.1 && horizontal > 0.05) {
            if (++data.waterWalkTicks > 12) {
                flags.flag(player, CheckType.JESUS, data.waterWalkTicks + " ticks walking on liquid");
                data.waterWalkTicks = 0;
            }
        } else {
            data.waterWalkTicks = 0;
        }
    }

    // ================================================================
    //                              TIMER
    // ================================================================

    /** A normal client sends at most 20 movement updates a second. */
    private void timer(Player player, PlayerData data) {
        long now = System.nanoTime();

        if (data.timerWindowStart == 0) {
            data.timerWindowStart = now;
        }

        if (now - data.timerWindowStart >= 1_000_000_000L) {
            int moves = data.timerMoves;
            data.timerWindowStart = now;
            data.timerMoves = 0;

            boolean lagging = Bukkit.getTPS()[0] < tracker.config().minTps();
            boolean exempt = tracker.exempt(player) || lagging
                    || AnticheatTracker.tick() - data.teleportTick < 60;

            if (!exempt && moves > 23) {
                if (data.addBuffer(CheckType.TIMER, 1) >= 3) {
                    flags.flag(player, CheckType.TIMER, moves + " movement updates in 1s (max 20)");
                    data.setBuffer(CheckType.TIMER, 1);
                }
            } else {
                data.addBuffer(CheckType.TIMER, -0.5);
            }
        }

        data.timerMoves++;
    }
}
