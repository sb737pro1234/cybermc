package me.sbpro.cyberfastplace.listeners;

import me.sbpro.cyberfastplace.CyberFastPlace;
import me.sbpro.cyberfastplace.Messages;
import me.sbpro.cyberfastplace.manager.FastPlaceManager;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.WorldBorder;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.type.Farmland;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.util.Vector;

import java.util.Set;

/**
 * Right-clicking a block with fastplace on places a line of the held block from the clicked face
 * (crops: along the direction of the click on farmland), up to the player's amount and what they carry.
 *
 * The line stops at the world height, the world border, a block that can't be replaced, or (saplings/crops)
 * ground they can't grow on. Only the blocks actually placed are taken from the inventory.
 */
public final class FastPlaceListener implements Listener {

    private static final int MAX_DISTANCE = 256;
    private static final Set<Material> SAPLING_GROUND = Set.of(
            Material.DIRT, Material.GRASS_BLOCK, Material.PODZOL, Material.COARSE_DIRT);

    private final FastPlaceManager manager;
    private final CyberFastPlace plugin;

    public FastPlaceListener(FastPlaceManager manager, CyberFastPlace plugin) {
        this.manager = manager;
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        Player player = event.getPlayer();
        Block clicked = event.getClickedBlock();
        if (clicked == null || clicked.getType() == Material.AIR || !manager.isEnabled(player.getUniqueId())) {
            return;
        }

        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand.getType().isAir()) {
            return;
        }
        Material item = hand.getType();

        if (item == Material.SPAWNER) {
            event.setCancelled(true);
            player.sendMessage(Messages.CANNOT_PLACE_SPAWNERS);
            return;
        }

        Material crop = cropFor(item);
        boolean isCrop = crop != null;
        if (!isCrop && !(item.isBlock() && item.isItem())) {
            return;
        }
        Material placing = isCrop ? crop : item;

        int amount = manager.getAmount(player.getUniqueId());
        int available = count(player.getInventory(), item);
        if (amount <= 0 || available == 0) {
            return;
        }
        int toPlace = Math.min(amount, available);

        plugin.debug("Starting placement - Item: " + item.name() + ", Block: " + placing.name()
                + ", To Place: " + toPlace + ", Total Available: " + available);
        plugin.debug("Is Crop: " + isCrop + ", Is Sapling: " + isSapling(item));

        event.setCancelled(true);

        BlockFace direction = isCrop ? cropDirection(event, player) : event.getBlockFace();
        plugin.debug("Placement direction: " + direction.name()
                + (isCrop ? ", Clicked position: " + relativeClick(event) : ""));

        int placed = placeLine(player, clicked.getRelative(event.getBlockFace()), direction, placing, item, isCrop, toPlace);
        plugin.debug("Placement finished - Total placed: " + placed);

        if (placed > 0) {
            take(player.getInventory(), item, placed);
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        manager.disable(event.getPlayer().getUniqueId());
    }

    // ================================================================
    //                           PLACING
    // ================================================================

    /** Places up to {@code toPlace} blocks from {@code start} going {@code direction}. @return how many were placed */
    private int placeLine(Player player, Block start, BlockFace direction, Material placing, Material item,
                          boolean isCrop, int toPlace) {
        int placed = 0;
        Block block = start;
        for (int distance = 0; placed < toPlace && distance < MAX_DISTANCE; distance++) {
            plugin.debug("Placement loop - Placed: " + placed + ", Distance: " + distance
                    + ", Block: " + block.getType().name() + " @ " + block.getX() + "," + block.getY() + "," + block.getZ());

            if (!canPlace(player, block, item, isCrop)) {
                break;
            }
            block.setType(placing);
            placed++;
            plugin.debug("Placed block " + placed + " at " + block.getX() + "," + block.getY() + "," + block.getZ());
            block = block.getRelative(direction);
        }
        return placed;
    }

    /** Whether the line can carry on into this block (tells the player when the border stops it). */
    private boolean canPlace(Player player, Block block, Material item, boolean isCrop) {
        if (block.getY() >= block.getWorld().getMaxHeight() || block.getY() < block.getWorld().getMinHeight()) {
            plugin.debug("Stopped: World height boundary");
            return false;
        }

        WorldBorder border = player.getWorldBorder();
        if (border != null && !border.isInside(block.getLocation().add(0.5, 0.5, 0.5))) {
            player.sendMessage(Messages.STOPPED_AT_BORDER);
            return false;
        }

        if (!block.getType().isAir() && !block.isReplaceable()) {
            plugin.debug("Stopped: Block not replaceable - " + block.getType().name());
            return false;
        }

        Block below = block.getRelative(0, -1, 0);
        if (isSapling(item)) {
            if (!SAPLING_GROUND.contains(below.getType())) {
                plugin.debug("Stopped: Sapling - Invalid ground below: " + below.getType().name());
                return false;
            }
        } else if (isCrop) {
            plugin.debug("Checking crop - Below block type: " + below.getType().name()
                    + ", Block data: " + below.getBlockData().getClass().getSimpleName());
            if (!(below.getBlockData() instanceof Farmland)) {
                plugin.debug("Stopped: Crop - Not on farmland, block below is: " + below.getType().name());
                return false;
            }
        }
        return true;
    }

    private static boolean isSapling(Material material) {
        return material.name().endsWith("_SAPLING");
    }

    /** Seeds/vegetables -> the crop block they plant, otherwise null. */
    private static Material cropFor(Material material) {
        return switch (material) {
            case WHEAT_SEEDS -> Material.WHEAT;
            case BEETROOT_SEEDS -> Material.BEETROOTS;
            case CARROT -> Material.CARROTS;
            case POTATO -> Material.POTATOES;
            case MELON_SEEDS -> Material.MELON_STEM;
            case PUMPKIN_SEEDS -> Material.PUMPKIN_STEM;
            default -> null;
        };
    }

    // ================================================================
    //                       CROP DIRECTION
    // ================================================================

    /** Where on the clicked block they clicked (0-1 on each axis), or null. */
    private static Vector relativeClick(PlayerInteractEvent event) {
        Location point = event.getInteractionPoint();
        Block block = event.getClickedBlock();
        if (point == null || block == null) {
            return null;
        }
        return point.toVector().subtract(block.getLocation().toVector());
    }

    /** Towards the edge of the block they clicked nearest; the way they face when they clicked the middle. */
    private static BlockFace cropDirection(PlayerInteractEvent event, Player player) {
        Vector click = relativeClick(event);
        if (click == null) {
            return player.getFacing();
        }
        double offsetX = click.getX() - 0.5;
        double offsetZ = click.getZ() - 0.5;
        if (Math.abs(offsetX) < 0.1 && Math.abs(offsetZ) < 0.1) {
            return player.getFacing();
        }
        if (Math.abs(offsetX) > Math.abs(offsetZ)) {
            return offsetX > 0.0 ? BlockFace.EAST : BlockFace.WEST;
        }
        return offsetZ > 0.0 ? BlockFace.SOUTH : BlockFace.NORTH;
    }

    // ================================================================
    //                          INVENTORY
    // ================================================================

    private static int count(PlayerInventory inventory, Material material) {
        int total = 0;
        for (ItemStack stack : inventory.getContents()) {
            if (stack != null && stack.getType() == material) {
                total += stack.getAmount();
            }
        }
        return total;
    }

    /** Takes from the main inventory first, then the hotbar, and the held stack last. */
    private static void take(PlayerInventory inventory, Material material, int amount) {
        int remaining = amount;
        int held = inventory.getHeldItemSlot();
        for (int slot = 9; slot < 36 && remaining > 0; slot++) {
            remaining = takeFrom(inventory, slot, material, remaining);
        }
        for (int slot = 0; slot < 9 && remaining > 0; slot++) {
            if (slot != held) {
                remaining = takeFrom(inventory, slot, material, remaining);
            }
        }
        if (remaining > 0) {
            takeFrom(inventory, held, material, remaining);
        }
    }

    /** @return how many are still left to take */
    private static int takeFrom(PlayerInventory inventory, int slot, Material material, int remaining) {
        ItemStack stack = inventory.getItem(slot);
        if (stack == null || stack.getType() != material) {
            return remaining;
        }
        if (stack.getAmount() <= remaining) {
            inventory.setItem(slot, null);
            return remaining - stack.getAmount();
        }
        stack.setAmount(stack.getAmount() - remaining);
        inventory.setItem(slot, stack);
        return 0;
    }
}
