package me.sbpro.cyberserverutils.commands.laggychunks;

import java.util.List;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

import me.sbpro.cyberserverutils.Messages;

/** Click a chunk to /tp to a safe spot in its middle; arrows change page, the clock scans again. */
public final class LaggyChunksMenuListener implements Listener {

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder(false) instanceof LaggyChunksMenuHolder holder)) {
            return;
        }
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player) || event.getClickedInventory() != event.getView().getTopInventory()) {
            return;
        }

        int slot = event.getRawSlot();
        if (slot == LaggyChunksMenuHolder.PREVIOUS_SLOT || slot == LaggyChunksMenuHolder.NEXT_SLOT) {
            int page = holder.page() + (slot == LaggyChunksMenuHolder.NEXT_SLOT ? 1 : -1);
            player.openInventory(new LaggyChunksMenuHolder(holder.results(), holder.threshold(), page).getInventory());
            return;
        }

        if (slot == LaggyChunksMenuHolder.REFRESH_SLOT) {
            List<ChunkResult> results = ChunkResult.scan(holder.threshold());
            if (results.isEmpty()) {
                player.closeInventory();
                player.sendMessage(Messages.noLaggyChunks(holder.threshold()));
                return;
            }
            player.openInventory(new LaggyChunksMenuHolder(results, holder.threshold(), holder.page()).getInventory());
            return;
        }

        ChunkResult result = holder.resultAt(slot);
        if (result == null) {
            return;
        }
        player.closeInventory();

        // Uses the server's /tp. Coordinates only work in your own world, so for another world
        // go to a player who is rendering the chunk instead.
        if (!player.getWorld().equals(result.world())) {
            player.sendMessage(Messages.laggyChunkOtherWorld(result.world().getName(), result.renderedBy().getFirst()));
            player.performCommand("tp " + result.renderedBy().getFirst());
            return;
        }
        Location target = safeLocation(result.world(), (result.x() << 4) + 8, (result.z() << 4) + 8, player.getLocation());
        player.performCommand("tp " + target.getX() + " " + target.getBlockY() + " " + target.getZ());
    }

    /**
     * Highest block in normal worlds. Worlds with a ceiling (the nether) search down from the player's height
     * for two air blocks over a solid one, falling back to the player's height.
     */
    private static Location safeLocation(World world, int x, int z, Location from) {
        Location base = new Location(world, x + 0.5, 0, z + 0.5, from.getYaw(), from.getPitch());
        if (!world.hasCeiling()) {
            base.setY(world.getHighestBlockYAt(x, z) + 1);
            return base;
        }
        // Player's height if they're in this world, otherwise the middle of it
        int startY = from.getWorld().equals(world) ? from.getBlockY() : world.getLogicalHeight() / 2;
        int start = Math.min(startY, world.getLogicalHeight() - 2);
        for (int y = start; y > world.getMinHeight(); y--) {
            Block feet = world.getBlockAt(x, y, z);
            Block below = feet.getRelative(0, -1, 0);
            if (feet.isPassable() && feet.getRelative(0, 1, 0).isPassable()
                    && below.getType().isSolid() && below.getType() != Material.LAVA) {
                base.setY(y);
                return base;
            }
        }
        base.setY(start);
        return base;
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder(false) instanceof LaggyChunksMenuHolder) {
            event.setCancelled(true);
        }
    }
}
