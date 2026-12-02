package me.sbpro.cyberstaff.anticheat;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Waterlogged;
import org.bukkit.entity.Boat;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Minecart;
import org.bukkit.entity.Shulker;
import org.bukkit.util.BoundingBox;

import java.util.EnumSet;
import java.util.Set;
import java.util.function.Predicate;

/** Server-side block checks around a player's position (the client's own onGround can't be trusted). */
public final class Physics {

    private static final double HALF_WIDTH = 0.3;

    /** Blocks that change movement in ways the simple checks don't model. */
    private static final Set<Material> COMPLEX = EnumSet.of(
            Material.COBWEB, Material.POWDER_SNOW, Material.HONEY_BLOCK, Material.SLIME_BLOCK,
            Material.BUBBLE_COLUMN, Material.SCAFFOLDING, Material.SWEET_BERRY_BUSH,
            Material.SOUL_SAND, Material.SOUL_SOIL, Material.MAGMA_BLOCK, Material.PISTON_HEAD,
            Material.MOVING_PISTON
    );

    private Physics() {
    }

    /** Standing on a block (or a boat/shulker) at this position. */
    public static boolean onGround(Location location) {
        BoundingBox feet = new BoundingBox(
                location.getX() - HALF_WIDTH, location.getY() - 0.08, location.getZ() - HALF_WIDTH,
                location.getX() + HALF_WIDTH, location.getY() + 0.01, location.getZ() + HALF_WIDTH);

        // Search one block lower too: fences/walls are 1.5 tall, so the block you stand on can be below your feet's block.
        BoundingBox search = feet.clone().expand(0, 0.6, 0);
        if (anyBlock(location.getWorld(), search, block -> collides(block, feet))) {
            return true;
        }
        return !location.getWorld().getNearbyEntities(feet.clone().expand(0.3), Physics::isStandable).isEmpty();
    }

    /** Any part of the body is in water or lava. */
    public static boolean inLiquid(Location location) {
        return anyBlock(location.getWorld(), body(location, 1.8), Physics::isLiquid);
    }

    public static boolean isLiquid(Block block) {
        if (block.isLiquid()) {
            return true;
        }
        Material type = block.getType();
        if (type == Material.BUBBLE_COLUMN || type == Material.KELP || type == Material.KELP_PLANT
                || type == Material.SEAGRASS || type == Material.TALL_SEAGRASS) {
            return true;
        }
        BlockData data = block.getBlockData();
        return data instanceof Waterlogged waterlogged && waterlogged.isWaterlogged();
    }

    /** On a ladder, vine, etc. */
    public static boolean climbing(Location location) {
        return anyBlock(location.getWorld(), body(location, 1.8), block -> Tag.CLIMBABLE.isTagged(block.getType()));
    }

    /** Touching cobwebs, slime, honey, scaffolding, bubble columns... (checks are paused near these). */
    public static boolean complex(Location location) {
        BoundingBox box = body(location, 1.8).expand(0.3, 0.6, 0.3);
        return anyBlock(location.getWorld(), box, block -> COMPLEX.contains(block.getType())
                || Tag.BEDS.isTagged(block.getType()));
    }

    /** Ice or blue ice under the player (very slippery, much faster). */
    public static boolean onIce(Location location) {
        BoundingBox below = new BoundingBox(
                location.getX() - HALF_WIDTH, location.getY() - 1.2, location.getZ() - HALF_WIDTH,
                location.getX() + HALF_WIDTH, location.getY() - 0.01, location.getZ() + HALF_WIDTH);
        return anyBlock(location.getWorld(), below, block -> Tag.ICE.isTagged(block.getType()));
    }

    /** A block right above the head (sprint-jumping under a ceiling is much faster). */
    public static boolean ceilingAbove(Location location) {
        BoundingBox head = new BoundingBox(
                location.getX() - HALF_WIDTH, location.getY() + 1.8, location.getZ() - HALF_WIDTH,
                location.getX() + HALF_WIDTH, location.getY() + 2.4, location.getZ() + HALF_WIDTH);
        return anyBlock(location.getWorld(), head, block -> !block.isPassable());
    }

    /** The block just under the feet is water/lava, with nothing solid to stand on. */
    public static boolean liquidBelow(Location location) {
        Block below = location.clone().subtract(0, 0.1, 0).getBlock();
        return below.isLiquid();
    }

    /** Shortest distance from a point to a box (0 if inside). */
    public static double distance(org.bukkit.util.Vector point, BoundingBox box) {
        double dx = Math.max(Math.max(box.getMinX() - point.getX(), 0), point.getX() - box.getMaxX());
        double dy = Math.max(Math.max(box.getMinY() - point.getY(), 0), point.getY() - box.getMaxY());
        double dz = Math.max(Math.max(box.getMinZ() - point.getZ(), 0), point.getZ() - box.getMaxZ());
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static BoundingBox body(Location location, double height) {
        return new BoundingBox(
                location.getX() - HALF_WIDTH, location.getY(), location.getZ() - HALF_WIDTH,
                location.getX() + HALF_WIDTH, location.getY() + height, location.getZ() + HALF_WIDTH);
    }

    /** The block's real collision shape (not its outline) touches the box. */
    private static boolean collides(Block block, BoundingBox box) {
        if (block.isPassable()) {
            return false;
        }
        for (BoundingBox part : block.getCollisionShape().getBoundingBoxes()) {
            if (part.clone().shift(block.getX(), block.getY(), block.getZ()).overlaps(box)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isStandable(Entity entity) {
        return entity instanceof Boat || entity instanceof Minecart || entity instanceof Shulker;
    }

    private static boolean anyBlock(World world, BoundingBox box, Predicate<Block> test) {
        int minX = (int) Math.floor(box.getMinX());
        int maxX = (int) Math.floor(box.getMaxX());
        int minY = (int) Math.floor(box.getMinY());
        int maxY = (int) Math.floor(box.getMaxY());
        int minZ = (int) Math.floor(box.getMinZ());
        int maxZ = (int) Math.floor(box.getMaxZ());

        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    if (test.test(world.getBlockAt(x, y, z))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
