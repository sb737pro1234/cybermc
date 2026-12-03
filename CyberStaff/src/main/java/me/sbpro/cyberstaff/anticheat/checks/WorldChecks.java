package me.sbpro.cyberstaff.anticheat.checks;

import me.sbpro.cyberstaff.anticheat.AnticheatTracker;
import me.sbpro.cyberstaff.anticheat.CheckType;
import me.sbpro.cyberstaff.anticheat.FlagManager;
import me.sbpro.cyberstaff.anticheat.PlayerData;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDamageAbortEvent;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.util.RayTraceResult;

import me.sbpro.cyberstaff.anticheat.AnticheatConfig;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

/**
 * FastBreak, Nuker, FastPlace, Scaffold and XRay.
 *
 * Break events fired by other plugins from inside a break (e.g. CyberSuperTools' 3x3 and tree
 * felling) are "nested" and ignored, so super tools never look like a nuker.
 */
public final class WorldChecks implements Listener {

    private static final BlockFace[] FACES = {
            BlockFace.UP, BlockFace.DOWN, BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST
    };

    private final AnticheatTracker tracker;
    private final FlagManager flags;

    /** Break events currently being handled, to spot plugin-fired breaks inside them. */
    private int breakDepth;
    private final Set<BlockBreakEvent> nested = Collections.newSetFromMap(new IdentityHashMap<>());

    public WorldChecks(AnticheatTracker tracker) {
        this.tracker = tracker;
        this.flags = tracker.flags();
    }

    // ================================================================
    //                        BREAKING (start)
    // ================================================================

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(BlockDamageEvent event) {
        PlayerData data = tracker.data(event.getPlayer());
        data.breakingBlock = event.getInstaBreak() ? null : event.getBlock();
        data.breakStartTick = AnticheatTracker.tick();
    }

    @EventHandler
    public void onDamageAbort(BlockDamageAbortEvent event) {
        tracker.data(event.getPlayer()).breakingBlock = null;
    }

    // ================================================================
    //                        BREAKING (finish)
    // ================================================================

    @EventHandler(priority = EventPriority.LOWEST)
    public void onBreakFirst(BlockBreakEvent event) {
        if (breakDepth > 0) {
            nested.add(event);
        }
        breakDepth++;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onBreak(BlockBreakEvent event) {
        breakDepth = Math.max(0, breakDepth - 1);
        boolean isNested = nested.remove(event);
        if (event.isCancelled()) {
            return;
        }

        Player player = event.getPlayer();
        if (tracker.exempt(player)) {
            return;
        }

        PlayerData data = tracker.data(player);
        Block block = event.getBlock();
        int tick = AnticheatTracker.tick();

        // Super tool extra blocks (3x3 etc.) still count for xray (stone mined, ores found),
        // but not for FastBreak/Nuker.
        if (!isNested) {
            fastBreak(player, data, block, tick);
            nuker(player, data, block, tick);
        }
        xray(player, data, block);
        if (isNested) {
            return; // don't clear the block the player is actually mining
        }

        data.breakingBlock = null;
    }

    private void fastBreak(Player player, PlayerData data, Block block, int tick) {
        float speed = block.getBreakSpeed(player);
        if (!player.isOnGround()) {
            speed *= 5; // jumping at the last moment shouldn't make the expected time 5x longer
        }
        if (speed >= 1 || speed <= 0 || !block.equals(data.breakingBlock)) {
            return; // instant break, unbreakable, or not tracked
        }

        int expected = (int) Math.ceil(1 / speed);
        int taken = tick - data.breakStartTick;

        if (taken < expected * 0.75 - 1) {
            if (data.addBuffer(CheckType.FAST_BREAK, 1) >= 2) {
                flags.flag(player, CheckType.FAST_BREAK, String.format("broke %s in %d ticks (needs %d)",
                        pretty(block.getType()), taken, expected));
                data.setBuffer(CheckType.FAST_BREAK, 0.5);
            }
        } else {
            data.addBuffer(CheckType.FAST_BREAK, -0.2);
        }
    }

    private void nuker(Player player, PlayerData data, Block block, int tick) {
        // More than 2 blocks in one tick (even instant breaking is 1 per tick)
        if (data.lastBreakTick == tick) {
            if (++data.breaksThisTick > 2) {
                flags.flag(player, CheckType.NUKER, data.breaksThisTick + " blocks broken in one tick");
            }
        } else {
            data.lastBreakTick = tick;
            data.breaksThisTick = 1;
        }

        // Out of reach
        double reach = 4.5;
        AttributeInstance attribute = player.getAttribute(Attribute.BLOCK_INTERACTION_RANGE);
        if (attribute != null) {
            reach = attribute.getValue();
        }
        if (player.getGameMode() == org.bukkit.GameMode.CREATIVE) {
            reach += 0.5; // vanilla creative bonus
        }
        double max = reach + 1.5;
        double distance = player.getEyeLocation().distance(block.getLocation().add(0.5, 0.5, 0.5));

        if (distance > max) {
            if (data.addBuffer(CheckType.NUKER, 1) >= 2) {
                flags.flag(player, CheckType.NUKER, String.format("broke a block %.1f blocks away (max %.1f)", distance, max));
                data.setBuffer(CheckType.NUKER, 0);
            }
        }
    }

    // ================================================================
    //                              XRAY
    // ================================================================

    private void xray(Player player, PlayerData data, Block block) {
        Material type = block.getType();
        long now = System.currentTimeMillis();
        long window = tracker.config().xrayWindowMinutes() * 60_000L;

        prune(data, now, window);
        data.recentBreaks.put(block.getLocation(), type);

        if (isStone(type)) {
            data.stoneBreaks.addLast(now);
            return;
        }
        AnticheatConfig.OreGroup group = tracker.config().xrayGroup(type);
        if (group == null) {
            return;
        }

        // Part of a vein already counted (the same ore within 3 blocks in the last minute)?
        Location location = block.getLocation();
        boolean sameVein = false;
        for (Map.Entry<Location, PlayerData.OreHit> ore : data.recentOres.entrySet()) {
            if (ore.getValue().group().equals(group.name())
                    && ore.getKey().getWorld().equals(location.getWorld())
                    && ore.getKey().distanceSquared(location) <= 9
                    && now - ore.getValue().time() < 60_000) {
                sameVein = true;
                break;
            }
        }
        data.recentOres.put(location, new PlayerData.OreHit(group.name(), now));
        if (sameVein) {
            return;
        }

        // Found through a cave / someone else's tunnel = legit. Only count ores that were fully hidden.
        if (exposed(data, block)) {
            data.exposedVeins.computeIfAbsent(group.name(), ignored -> new ArrayDeque<>()).addLast(now);
            return;
        }
        Deque<Long> veinTimes = data.hiddenVeins.computeIfAbsent(group.name(), ignored -> new ArrayDeque<>());
        veinTimes.addLast(now);

        int veins = veinTimes.size();
        int stone = data.stoneBreaks.size();

        if (veins >= group.minHiddenVeins() && stone < veins * group.maxStonePerVein()) {
            flags.flag(player, CheckType.XRAY, String.format("%d hidden %s veins, only %d stone mined in %dm",
                    veins, group.name().replace('-', ' '), stone, tracker.config().xrayWindowMinutes()));
        }
    }

    /**
     * Open space (air/water/lava) this big or bigger next to the ore counts as a real cave.
     * Smaller sealed pockets can't be seen without xray, so ores touching them still count as hidden.
     */
    private static final int CAVE_SIZE = 24;

    /** Touching a real cave (not the player's own tunnel, not a tiny sealed pocket). */
    private boolean exposed(PlayerData data, Block block) {
        Set<Block> seen = new java.util.HashSet<>();
        seen.add(block);
        for (BlockFace face : FACES) {
            Block side = block.getRelative(face);
            if (seen.contains(side) || !isOpen(data, side)) {
                continue;
            }
            // Flood fill the open space; stop as soon as it's cave-sized.
            Set<Block> space = new java.util.HashSet<>();
            Deque<Block> queue = new ArrayDeque<>();
            queue.add(side);
            space.add(side);
            while (!queue.isEmpty()) {
                if (space.size() >= CAVE_SIZE) {
                    return true;
                }
                Block current = queue.poll();
                for (BlockFace next : FACES) {
                    Block neighbour = current.getRelative(next);
                    if (!space.contains(neighbour) && isOpen(data, neighbour)) {
                        space.add(neighbour);
                        queue.add(neighbour);
                    }
                }
            }
            seen.addAll(space);
        }
        return false;
    }

    /** Air/water/lava that the player didn't dig out themselves. */
    private static boolean isOpen(PlayerData data, Block block) {
        if (!block.getWorld().isChunkLoaded(block.getX() >> 4, block.getZ() >> 4)) {
            return false;
        }
        Material type = block.getType();
        boolean open = type.isAir() || type == Material.WATER || type == Material.LAVA;
        return open && !data.recentBreaks.containsKey(block.getLocation());
    }

    /** /flags xray: the live numbers behind the xray check, so staff can see why it did or didn't flag. */
    public static java.util.List<String> xrayStats(AnticheatTracker tracker, Player player) {
        PlayerData data = tracker.data(player);
        long now = System.currentTimeMillis();
        int minutes = tracker.config().xrayWindowMinutes();
        prune(data, now, minutes * 60_000L);

        int stone = data.stoneBreaks.size();
        java.util.List<String> lines = new java.util.ArrayList<>();
        lines.add(stone + " stone mined in the last " + minutes + "m");

        java.util.Set<String> groups = new java.util.TreeSet<>(data.hiddenVeins.keySet());
        groups.addAll(data.exposedVeins.keySet());
        for (String name : groups) {
            AnticheatConfig.OreGroup group = tracker.config().xrayGroup(name);
            int hidden = data.hiddenVeins.getOrDefault(name, new ArrayDeque<>()).size();
            int exposed = data.exposedVeins.getOrDefault(name, new ArrayDeque<>()).size();
            if (hidden == 0 && exposed == 0) {
                continue;
            }
            String needs = group == null ? "" : String.format(" | flags at %d+ hidden & under %d stone",
                    group.minHiddenVeins(), Math.max(hidden, group.minHiddenVeins()) * group.maxStonePerVein());
            lines.add(String.format("%s: %d hidden, %d in caves%s", name.replace('-', ' '), hidden, exposed, needs));
        }
        return lines;
    }

    private static void prune(PlayerData data, long now, long window) {
        while (!data.stoneBreaks.isEmpty() && now - data.stoneBreaks.peekFirst() > window) {
            data.stoneBreaks.removeFirst();
        }
        for (Map<String, Deque<Long>> veins : java.util.List.of(data.hiddenVeins, data.exposedVeins)) {
            for (Deque<Long> veinTimes : veins.values()) {
                while (!veinTimes.isEmpty() && now - veinTimes.peekFirst() > window) {
                    veinTimes.removeFirst();
                }
            }
        }
        Iterator<PlayerData.OreHit> ores = data.recentOres.values().iterator();
        while (ores.hasNext()) {
            if (now - ores.next().time() > 60_000) {
                ores.remove();
            }
        }
    }

    private static boolean isStone(Material type) {
        return Tag.BASE_STONE_OVERWORLD.isTagged(type)
                || Tag.BASE_STONE_NETHER.isTagged(type);
    }

    // ================================================================
    //                             PLACING
    // ================================================================

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        if (tracker.exempt(player)) {
            return;
        }
        PlayerData data = tracker.data(player);

        fastPlace(player, data);
        scaffold(player, data, event);
    }

    private void fastPlace(Player player, PlayerData data) {
        long now = System.currentTimeMillis();
        if (now - data.placeWindowStart >= 1000) {
            data.placeWindowStart = now;
            data.placesThisSecond = 0;
        }

        int max = tracker.config().maxPlacesPerSecond();
        if (++data.placesThisSecond > max) {
            if (data.addBuffer(CheckType.FAST_PLACE, 1) >= 3) {
                flags.flag(player, CheckType.FAST_PLACE, data.placesThisSecond + " blocks placed in 1s (max " + max + ")");
                data.setBuffer(CheckType.FAST_PLACE, 0);
            }
        }
    }

    /** The block clicked on must be the one the player is looking at. */
    private void scaffold(Player player, PlayerData data, BlockPlaceEvent event) {
        Block against = event.getBlockAgainst();
        Block placed = event.getBlockPlaced();
        if (against.equals(placed)) {
            return; // replacing grass/water etc.
        }

        RayTraceResult hit = player.rayTraceBlocks(6, FluidCollisionMode.NEVER);
        Block looked = hit != null ? hit.getHitBlock() : null;

        boolean lookingAtIt = looked != null && (looked.equals(against) || looked.equals(placed));
        if (!lookingAtIt) {
            if (data.addBuffer(CheckType.SCAFFOLD, 1) >= 4) {
                flags.flag(player, CheckType.SCAFFOLD, String.format("placed %s without looking at it (pitch %.0f)",
                        pretty(placed.getType()), player.getLocation().getPitch()));
                data.setBuffer(CheckType.SCAFFOLD, 1);
            }
        } else {
            data.addBuffer(CheckType.SCAFFOLD, -0.5);
        }
    }

    private static String pretty(Material material) {
        return material.name().toLowerCase().replace('_', ' ');
    }
}
