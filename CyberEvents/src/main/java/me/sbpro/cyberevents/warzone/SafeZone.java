package me.sbpro.cyberevents.warzone;

import org.bukkit.Location;
import org.bukkit.util.Vector;

/**
 * The warzone safe zone: a rectangle of blocks (min..max inclusive on X and Z) covering the full world height.
 * In exact coordinates it spans minX..maxX+1 and minZ..maxZ+1.
 */
public record SafeZone(String world, int minX, int minZ, int maxX, int maxZ) {

    public static SafeZone of(Location a, Location b) {
        return new SafeZone(a.getWorld().getName(),
                Math.min(a.getBlockX(), b.getBlockX()), Math.min(a.getBlockZ(), b.getBlockZ()),
                Math.max(a.getBlockX(), b.getBlockX()), Math.max(a.getBlockZ(), b.getBlockZ()));
    }

    public boolean inWorld(Location location) {
        return location.getWorld() != null && location.getWorld().getName().equals(world);
    }

    public boolean contains(Location location) {
        return inWorld(location) && containsBlock(location.getBlockX(), location.getBlockZ());
    }

    public boolean containsBlock(int x, int z) {
        return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
    }

    /** Horizontal distance from a point outside the zone to its border (0 when inside). */
    public double distanceOutside(double x, double z) {
        double dx = Math.max(Math.max(minX - x, 0), x - (maxX + 1));
        double dz = Math.max(Math.max(minZ - z, 0), z - (maxZ + 1));
        return Math.sqrt(dx * dx + dz * dz);
    }

    /**
     * Horizontal unit vector pointing out of the zone: away from the nearest border point when outside,
     * towards the nearest edge when inside.
     */
    public Vector outward(Location location) {
        double x = location.getX();
        double z = location.getZ();

        if (!contains(location)) {
            double nx = clamp(x, minX, maxX + 1);
            double nz = clamp(z, minZ, maxZ + 1);
            Vector away = new Vector(x - nx, 0, z - nz);
            if (away.lengthSquared() > 1.0E-4) return away.normalize();
            // Right on the border: use the nearest edge instead
        }

        double west = x - minX;
        double east = (maxX + 1) - x;
        double north = z - minZ;
        double south = (maxZ + 1) - z;
        double nearest = Math.min(Math.min(west, east), Math.min(north, south));

        if (nearest == west) return new Vector(-1, 0, 0);
        if (nearest == east) return new Vector(1, 0, 0);
        if (nearest == north) return new Vector(0, 0, -1);
        return new Vector(0, 0, 1);
    }

    /** The block column just outside the nearest edge (for sending someone out who's stuck inside). */
    public int[] nearestExitColumn(Location location) {
        int bx = location.getBlockX();
        int bz = location.getBlockZ();
        Vector out = outward(location);

        if (out.getX() < 0) return new int[]{minX - 1, bz};
        if (out.getX() > 0) return new int[]{maxX + 1, bz};
        if (out.getZ() < 0) return new int[]{bx, minZ - 1};
        return new int[]{bx, maxZ + 1};
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
