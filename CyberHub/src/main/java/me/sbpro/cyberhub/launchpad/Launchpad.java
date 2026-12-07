package me.sbpro.cyberhub.launchpad;

import java.util.LinkedHashSet;
import java.util.Set;

import org.bukkit.block.Block;
import org.bukkit.util.Vector;

/**
 * One launchpad: the blocks that trigger it, the peak players are launched to,
 * and the landing spot they glide down to. All in one world.
 */
public final class Launchpad {

    /** A block position inside the pad's world. */
    public record BlockPos(int x, int y, int z) {

        public static BlockPos of(Block block) {
            return new BlockPos(block.getX(), block.getY(), block.getZ());
        }

        /** "x,y,z" for launchpads.yml. */
        public String serialize() {
            return x + "," + y + "," + z;
        }

        public static BlockPos parse(String text) {
            String[] parts = text.split(",");
            if (parts.length != 3) return null;
            try {
                return new BlockPos(Integer.parseInt(parts[0].trim()),
                        Integer.parseInt(parts[1].trim()),
                        Integer.parseInt(parts[2].trim()));
            } catch (NumberFormatException e) {
                return null;
            }
        }
    }

    private final String name;
    private final String world;
    private final Set<BlockPos> blocks = new LinkedHashSet<>();
    private Vector peak;
    private Vector landing;

    public Launchpad(String name, String world) {
        this.name = name;
        this.world = world;
    }

    public String name() { return name; }

    public String world() { return world; }

    public Set<BlockPos> blocks() { return blocks; }

    public Vector peak() { return peak == null ? null : peak.clone(); }

    public void peak(Vector peak) { this.peak = peak; }

    public Vector landing() { return landing == null ? null : landing.clone(); }

    public void landing(Vector landing) { this.landing = landing; }

    /** Only pads with both a peak and a landing launch anyone. */
    public boolean isReady() {
        return peak != null && landing != null;
    }
}
