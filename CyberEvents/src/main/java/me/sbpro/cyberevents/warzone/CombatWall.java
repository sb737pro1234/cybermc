package me.sbpro.cyberevents.warzone;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.GlassPane;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.util.BlockVector;
import org.bukkit.util.Vector;

import me.sbpro.cyberevents.CyberEvents;
import me.sbpro.cyberevents.Messages;

/**
 * The red glass wall combat-tagged players see. When a tagged player is within {@link #RANGE} blocks of the safe
 * zone, a 5 wide x 6 tall patch of fake red stained glass panes appears on the zone's edge in front of them and
 * follows them as they move. The panes only exist on that player's client, nothing is placed in the world.
 * <p>
 * Also pushes tagged players out if they're inside the zone (tagged while inside, logged in there, etc.).
 */
public final class CombatWall implements Listener {

    /** Show the wall within this many blocks of the safe zone. */
    private static final double RANGE = 5;
    /** The patch reaches this many blocks either side of you along the edge (2 → 5 wide). */
    private static final int HALF_WIDTH = 2;
    /** The patch goes from 1 block below your feet to 4 above (6 tall). */
    private static final int BELOW = 1;
    private static final int ABOVE = 4;

    /** Ticks between pushes while a tagged player is inside the zone. */
    private static final int PUSH_EVERY = 10;
    /** Still inside after this many ticks of pushing: put them just outside the nearest edge. */
    private static final int SEND_OUT_AFTER = 100;
    private static final double PUSH_STRENGTH = 0.8;
    private static final double PUSH_UP = 0.35;

    private static final GlassPane PANE = (GlassPane) Material.RED_STAINED_GLASS_PANE.createBlockData();

    private final CyberEvents plugin;
    /** Which fake panes each player currently sees. */
    private final Map<UUID, Map<BlockVector, BlockData>> shown = new HashMap<>();
    /** How long each tagged player has been inside the zone. */
    private final Map<UUID, Integer> insideTicks = new HashMap<>();

    private int tick;

    public CombatWall(CyberEvents plugin) {
        this.plugin = plugin;
    }

    public void start() {
        Bukkit.getScheduler().runTaskTimer(plugin, this::update, 2L, 2L);
    }

    private void update() {
        tick += 2;
        // Every second, send every pane again in case the client dropped one (e.g. it tried to break it)
        boolean resendAll = tick % 20 == 0;

        SafeZone zone = plugin.safeZones().zone();

        for (Player player : Bukkit.getOnlinePlayers()) {
            UUID id = player.getUniqueId();
            Location at = player.getLocation();

            if (zone == null || !zone.inWorld(at) || player.isDead() || !plugin.combat().isRestricted(player)) {
                insideTicks.remove(id);
                clear(player);
                continue;
            }

            if (zone.contains(at)) {
                clear(player);
                pushOut(player, zone);
                continue;
            }
            insideTicks.remove(id);

            if (zone.distanceOutside(at.getX(), at.getZ()) > RANGE) {
                clear(player);
                continue;
            }

            show(player, wallFor(player, zone), resendAll);
        }
    }

    // ------------------------------------------------------------ The wall

    /**
     * The edge blocks of the zone facing the player, in a 5 wide patch nearest to them, each with its pane shape.
     * Panes always join along the zone's edge (not just to the other fake panes), so the wall looks solid even at
     * the ends of the patch and next to real blocks.
     */
    private static Map<BlockVector, BlockData> wallFor(Player player, SafeZone zone) {
        Location at = player.getLocation();
        World world = at.getWorld();
        int px = at.getBlockX();
        int py = at.getBlockY();
        int pz = at.getBlockZ();

        // Nearest zone column to the player
        int cx = Math.max(zone.minX(), Math.min(zone.maxX(), px));
        int cz = Math.max(zone.minZ(), Math.min(zone.maxZ(), pz));

        int minY = Math.max(world.getMinHeight(), py - BELOW);
        int maxY = Math.min(world.getMaxHeight() - 1, py + ABOVE);

        Map<BlockVector, BlockData> wall = new HashMap<>();
        for (int x = cx - HALF_WIDTH; x <= cx + HALF_WIDTH; x++) {
            for (int z = cz - HALF_WIDTH; z <= cz + HALF_WIDTH; z++) {
                if (!zone.containsBlock(x, z) || !facesPlayer(zone, x, z, px, pz)) continue;

                BlockData shape = paneShape(zone, x, z);
                for (int y = minY; y <= maxY; y++) {
                    if (canFake(world.getBlockAt(x, y, z))) wall.put(new BlockVector(x, y, z), shape);
                }
            }
        }
        return wall;
    }

    /** A pane joined along the zone edge(s) this column is on: straight on a side, an L on a corner. */
    private static BlockData paneShape(SafeZone zone, int x, int z) {
        GlassPane pane = (GlassPane) PANE.clone();
        if (x == zone.minX() || x == zone.maxX()) {
            // West/east edge, runs north-south
            if (z > zone.minZ()) pane.setFace(BlockFace.NORTH, true);
            if (z < zone.maxZ()) pane.setFace(BlockFace.SOUTH, true);
        }
        if (z == zone.minZ() || z == zone.maxZ()) {
            // North/south edge, runs east-west
            if (x > zone.minX()) pane.setFace(BlockFace.WEST, true);
            if (x < zone.maxX()) pane.setFace(BlockFace.EAST, true);
        }
        return pane;
    }

    /** Edge columns on the side(s) of the zone the player is on. */
    private static boolean facesPlayer(SafeZone zone, int x, int z, int px, int pz) {
        return (x == zone.minX() && px < zone.minX())
                || (x == zone.maxX() && px > zone.maxX())
                || (z == zone.minZ() && pz < zone.minZ())
                || (z == zone.maxZ() && pz > zone.maxZ());
    }

    /** Only replace air and things you can walk through anyway (grass, flowers, snow layers...), never liquids. */
    private static boolean canFake(Block block) {
        return block.getType().isAir() || (block.isReplaceable() && !block.isLiquid());
    }

    private void show(Player player, Map<BlockVector, BlockData> wall, boolean resendAll) {
        World world = player.getWorld();
        Map<BlockVector, BlockData> before = shown.getOrDefault(player.getUniqueId(), Map.of());
        if (!resendAll && wall.equals(before)) return;

        Map<Location, BlockData> changes = new HashMap<>();

        // Panes that moved away: show the real block again
        for (BlockVector old : before.keySet()) {
            if (!wall.containsKey(old)) {
                Location location = old.toLocation(world);
                changes.put(location, location.getBlock().getBlockData());
            }
        }

        // Whenever the patch changes, send all of it, so every pane keeps the right shape
        wall.forEach((pane, data) -> changes.put(pane.toLocation(world), data));

        if (!changes.isEmpty()) player.sendMultiBlockChange(changes);

        if (wall.isEmpty()) shown.remove(player.getUniqueId());
        else shown.put(player.getUniqueId(), wall);
    }

    /** Takes the wall away (shows the real blocks again). */
    public void clear(Player player) {
        Map<BlockVector, BlockData> wall = shown.remove(player.getUniqueId());
        if (wall == null || wall.isEmpty()) return;

        World world = player.getWorld();
        Map<Location, BlockData> changes = new HashMap<>();
        for (BlockVector pane : wall.keySet()) {
            Location location = pane.toLocation(world);
            changes.put(location, location.getBlock().getBlockData());
        }
        player.sendMultiBlockChange(changes);
    }

    public void clearAll() {
        for (UUID id : List.copyOf(shown.keySet())) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) clear(player);
        }
        shown.clear();
    }

    // ------------------------------------------------------------ Pushing out

    private void pushOut(Player player, SafeZone zone) {
        UUID id = player.getUniqueId();
        int ticks = insideTicks.merge(id, 2, Integer::sum);

        if (player.isInsideVehicle()) player.leaveVehicle();

        if (ticks >= SEND_OUT_AFTER) {
            sendOut(player, zone);
            insideTicks.remove(id);
            return;
        }

        if (ticks == 2 || ticks % PUSH_EVERY == 0) {
            if (ticks == 2) player.sendMessage(Messages.PUSHED_OUT);

            Vector push = zone.outward(player.getLocation()).multiply(PUSH_STRENGTH).setY(PUSH_UP);
            player.setVelocity(push);
            player.playSound(Messages.SOUND_BOUNCE);
        }
    }

    /** Puts the player on the ground just outside the nearest edge. */
    private static void sendOut(Player player, SafeZone zone) {
        Location at = player.getLocation();
        World world = at.getWorld();
        int[] column = zone.nearestExitColumn(at);

        // Same height if there's room to stand there, otherwise on top of the highest block
        int y = at.getBlockY();
        boolean room = world.getBlockAt(column[0], y, column[1]).isPassable()
                && world.getBlockAt(column[0], y + 1, column[1]).isPassable()
                && world.getBlockAt(column[0], y - 1, column[1]).isSolid();
        if (!room) y = world.getHighestBlockYAt(column[0], column[1]) + 1;

        Location target = new Location(world, column[0] + 0.5, y, column[1] + 0.5, at.getYaw(), at.getPitch());
        player.teleport(target, PlayerTeleportEvent.TeleportCause.PLUGIN);
        player.playSound(Messages.SOUND_BOUNCE);
    }

    // ------------------------------------------------------------ Cleanup

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        shown.remove(event.getPlayer().getUniqueId());
        insideTicks.remove(event.getPlayer().getUniqueId());
    }

    // The client forgets fake blocks in worlds it leaves, so just forget them here too
    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        shown.remove(event.getPlayer().getUniqueId());
    }
}
