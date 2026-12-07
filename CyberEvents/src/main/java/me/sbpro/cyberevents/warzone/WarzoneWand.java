package me.sbpro.cyberevents.warzone;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import me.sbpro.cyberevents.CyberEvents;
import me.sbpro.cyberevents.Messages;
import me.sbpro.cyberevents.Permissions;

/**
 * The warzone wand: left click a block for point 1, right click for point 2. As soon as both are set (in the same
 * world) that area becomes the safe zone. Holding the wand shows the current border with red particles.
 */
public final class WarzoneWand implements Listener {

    /** How far along each edge (either side of you) the border particles are drawn. */
    private static final int PREVIEW_RANGE = 24;
    private static final Particle.DustOptions PREVIEW_DUST = new Particle.DustOptions(Color.RED, 1.2F);

    private final CyberEvents plugin;
    private final NamespacedKey key;
    private final Map<UUID, Location[]> selections = new HashMap<>();

    public WarzoneWand(CyberEvents plugin) {
        this.plugin = plugin;
        this.key = new NamespacedKey(plugin, "warzone_wand");
    }

    public void give(Player player) {
        ItemStack wand = new ItemStack(Material.BLAZE_ROD);
        wand.editMeta(meta -> {
            meta.displayName(Messages.WAND_NAME);
            meta.lore(Messages.WAND_LORE);
            meta.setEnchantmentGlintOverride(true);
            meta.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);
        });
        player.getInventory().addItem(wand).values()
                .forEach(left -> player.getWorld().dropItemNaturally(player.getLocation(), left));
    }

    public boolean isWand(ItemStack item) {
        return item != null && !item.isEmpty()
                && item.getPersistentDataContainer().has(key, PersistentDataType.BYTE);
    }

    /** Every half a second: show the border to anyone holding the wand. */
    public void start() {
        plugin.getServer().getScheduler().runTaskTimer(plugin, () -> {
            SafeZone zone = plugin.safeZones().zone();
            if (zone == null) return;

            for (Player player : plugin.getServer().getOnlinePlayers()) {
                if (isWand(player.getInventory().getItemInMainHand()) && zone.inWorld(player.getLocation())) {
                    drawBorder(player, zone);
                }
            }
        }, 10L, 10L);
    }

    private void drawBorder(Player player, SafeZone zone) {
        Location at = player.getLocation();
        double px = at.getX();
        double pz = at.getZ();
        double x0 = zone.minX();
        double x1 = zone.maxX() + 1;
        double z0 = zone.minZ();
        double z1 = zone.maxZ() + 1;

        for (double y = at.getY() + 0.5; y <= at.getY() + 1.5; y += 1) {
            // North and south edges
            for (double x = Math.max(x0, Math.floor(px) - PREVIEW_RANGE); x <= Math.min(x1, px + PREVIEW_RANGE); x += 0.5) {
                if (Math.abs(pz - z0) <= PREVIEW_RANGE) dust(player, x, y, z0);
                if (Math.abs(pz - z1) <= PREVIEW_RANGE) dust(player, x, y, z1);
            }
            // West and east edges
            for (double z = Math.max(z0, Math.floor(pz) - PREVIEW_RANGE); z <= Math.min(z1, pz + PREVIEW_RANGE); z += 0.5) {
                if (Math.abs(px - x0) <= PREVIEW_RANGE) dust(player, x0, y, z);
                if (Math.abs(px - x1) <= PREVIEW_RANGE) dust(player, x1, y, z);
            }
        }
    }

    private static void dust(Player player, double x, double y, double z) {
        player.spawnParticle(Particle.DUST, x, y, z, 1, 0, 0, 0, 0, PREVIEW_DUST);
    }

    // ------------------------------------------------------------ Selecting

    @EventHandler(priority = EventPriority.LOW)
    public void onClick(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || !isWand(event.getItem())) return;

        Player player = event.getPlayer();
        if (!player.hasPermission(Permissions.ADMIN)) return;

        Block block = event.getClickedBlock();
        int point;
        if (event.getAction() == Action.LEFT_CLICK_BLOCK) point = 1;
        else if (event.getAction() == Action.RIGHT_CLICK_BLOCK) point = 2;
        else return;

        event.setCancelled(true);

        Location[] selection = selections.computeIfAbsent(player.getUniqueId(), id -> new Location[2]);
        selection[point - 1] = block.getLocation();
        player.playSound(Messages.SOUND_WAND);

        Location other = selection[point == 1 ? 1 : 0];
        if (other == null) {
            player.sendMessage(Messages.pointSetWaiting(point, block.getX(), block.getY(), block.getZ()));
            return;
        }

        player.sendMessage(Messages.pointSet(point, block.getX(), block.getY(), block.getZ()));

        if (!other.getWorld().equals(block.getWorld())) {
            player.sendMessage(Messages.POINTS_DIFFERENT_WORLDS);
            return;
        }

        SafeZone zone = SafeZone.of(selection[0], selection[1]);
        plugin.safeZones().setZone(zone);
        // Start fresh next time, so re-selecting doesn't briefly mix a new point with an old one
        selections.remove(player.getUniqueId());
        player.sendMessage(Messages.zoneSet(zone));
        player.playSound(Messages.SOUND_ZONE_SET);
    }

    // Creative mode: left clicking with the wand shouldn't break the block
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (isWand(event.getPlayer().getInventory().getItemInMainHand())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        selections.remove(event.getPlayer().getUniqueId());
    }
}
