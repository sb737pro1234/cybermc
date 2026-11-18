package me.sbpro.cyberrtp.teleport;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;

import me.sbpro.cyberrtp.CyberRTP;
import me.sbpro.cyberrtp.config.DimensionSettings;
import me.sbpro.cyberrtp.config.RtpDimension;

/**
 * Safe-location search. Kept the same as the original plugin; the only change is calling
 * Paper's {@link World#getChunkAtAsync(int, int, boolean)} directly instead of through reflection.
 */
public final class TeleportUtility {
    private final CyberRTP plugin;

    public TeleportUtility(CyberRTP plugin) {
        this.plugin = plugin;
    }

    /** Completes with a safe location, or {@code null} if none was found within the attempt limit. */
    public CompletableFuture<Location> findSafeLocation(RtpDimension dimension) {
        CompletableFuture<Location> future = new CompletableFuture<>();
        this.attempt(dimension, future, 0);
        return future;
    }

    private void attempt(RtpDimension dimension, CompletableFuture<Location> future, int attempt) {
        if (future.isDone()) {
            return;
        }
        if (attempt >= this.plugin.configManager().maxLocationAttempts()) {
            future.complete(null);
            return;
        }

        DimensionSettings settings = this.plugin.configManager().settings(dimension);
        World world = this.plugin.configManager().world(dimension);
        if (world == null) {
            future.complete(null);
            return;
        }

        CompletableFuture.supplyAsync(() -> this.randomCandidate(settings)).thenAccept(candidate -> {
            int chunkX = candidate.x() >> 4;
            int chunkZ = candidate.z() >> 4;
            world.getChunkAtAsync(chunkX, chunkZ, true).whenComplete((ignored, throwable) ->
                    this.plugin.getServer().getScheduler().runTask(this.plugin, () -> {
                        if (throwable != null) {
                            this.attempt(dimension, future, attempt + 1);
                            return;
                        }
                        Location location = this.validateCandidate(world, settings, candidate.x(), candidate.z());
                        if (location != null) {
                            future.complete(location);
                        } else {
                            this.attempt(dimension, future, attempt + 1);
                        }
                    }));
        });
    }

    private Candidate randomCandidate(DimensionSettings settings) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int minX = Math.min(settings.minX(), settings.maxX());
        int maxX = Math.max(settings.minX(), settings.maxX());
        int minZ = Math.min(settings.minZ(), settings.maxZ());
        int maxZ = Math.max(settings.minZ(), settings.maxZ());
        return new Candidate(random.nextInt(minX, maxX + 1), random.nextInt(minZ, maxZ + 1));
    }

    private Location validateCandidate(World world, DimensionSettings settings, int x, int z) {
        int minY = Math.max(Math.max(settings.minY(), world.getMinHeight()), 0);
        int maxY = Math.min(settings.maxY(), world.getMaxHeight() - 2);
        if (maxY <= minY) {
            return null;
        }

        // Scan from the top down for a 2-block-tall air pocket above solid ground.
        for (int y = maxY; y >= minY; y--) {
            Block feet = world.getBlockAt(x, y, z);
            Block head = feet.getRelative(BlockFace.UP);
            Block ground = feet.getRelative(BlockFace.DOWN);
            if (this.isSafeBody(feet) && this.isSafeBody(head) && this.isSafeGround(ground)) {
                return new Location(world, x + 0.5, y, z + 0.5,
                        ThreadLocalRandom.current().nextFloat(360.0F), 0.0F);
            }
        }
        return null;
    }

    private boolean isSafeBody(Block block) {
        Material type = block.getType();
        return block.isPassable()
                && !block.isLiquid()
                && type != Material.WATER
                && type != Material.LAVA
                && type != Material.POWDER_SNOW
                && type != Material.FIRE
                && type != Material.SOUL_FIRE;
    }

    private boolean isSafeGround(Block block) {
        Material type = block.getType();
        if (!type.isSolid() || block.isLiquid()) {
            return false;
        }
        return type != Material.WATER
                && type != Material.LAVA
                && type != Material.CACTUS
                && type != Material.MAGMA_BLOCK
                && type != Material.CAMPFIRE
                && type != Material.SOUL_CAMPFIRE
                && type != Material.FIRE
                && type != Material.SOUL_FIRE
                && type != Material.POWDER_SNOW
                && type != Material.BEDROCK;
    }

    private record Candidate(int x, int z) {
    }
}
