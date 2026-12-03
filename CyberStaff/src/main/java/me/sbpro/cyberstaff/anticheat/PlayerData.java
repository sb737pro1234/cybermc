package me.sbpro.cyberstaff.anticheat;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** Per-player state the checks keep between events (main thread only). */
public final class PlayerData {

    // ------------------------------------------------------------ timing (server ticks)

    public int joinTick;
    public int teleportTick = -1000;
    public int velocityUntilTick = -1000;
    public int bounceTick = -1000;
    public int glideTick = -1000;
    public int complexTick = -1000;

    // ------------------------------------------------------------ buffers (one per check)

    private final EnumMap<CheckType, Double> buffers = new EnumMap<>(CheckType.class);

    public double buffer(CheckType check) {
        return buffers.getOrDefault(check, 0.0);
    }

    /** Adds to a check's buffer and returns the new value. */
    public double addBuffer(CheckType check, double amount) {
        double value = Math.max(0, buffer(check) + amount);
        buffers.put(check, value);
        return value;
    }

    public void setBuffer(CheckType check, double value) {
        buffers.put(check, value);
    }

    // ------------------------------------------------------------ movement

    public boolean wasOnGround = true;
    public double lastDeltaY;
    public boolean lastMoveInAir;
    public int airTicks;
    public double groundY = Double.NaN;
    public int waterWalkTicks;
    public int risingTicks;
    public int liquidTick = -1000;

    // Timer: moves counted in the current second
    public long timerWindowStart;
    public int timerMoves;

    // ------------------------------------------------------------ combat

    public int lastAttackTick = -1;
    public int lastAttackedEntity = -1;
    public final Deque<Long> clicks = new ArrayDeque<>();
    public int clicksSinceCheck;

    // ------------------------------------------------------------ world

    public Block breakingBlock;
    public int breakStartTick;
    public int lastBreakTick = -1;
    public int breaksThisTick;
    public long placeWindowStart;
    public int placesThisSecond;

    // ------------------------------------------------------------ xray

    /** Recent breaks (time ms) of stone-like blocks, for the xray ratio. */
    public final Deque<Long> stoneBreaks = new ArrayDeque<>();
    /** Ore group (e.g. "diamond") -> times hidden veins of it were found. */
    public final Map<String, Deque<Long>> hiddenVeins = new java.util.HashMap<>();
    /** Ore group -> times veins of it were found next to a real cave (not counted, shown in /flags xray). */
    public final Map<String, Deque<Long>> exposedVeins = new java.util.HashMap<>();

    /** An ore mined recently, to group ores into veins. */
    public record OreHit(String group, long time) {
    }

    public final Map<Location, OreHit> recentOres = new LinkedHashMap<>();
    /** Blocks this player broke recently, so their own tunnels don't count as "exposed to air". */
    public final Map<Location, Material> recentBreaks = new LinkedHashMap<>(256, 0.75f, false) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Location, Material> eldest) {
            return size() > 400;
        }
    };
}
