package me.sbpro.cyberhub.launchpad;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import me.sbpro.cyberhub.Messages;
import me.sbpro.cyberhub.protection.HubProtectionListener;

/**
 * Launchpad triggers (walking onto a pad block), launch guards (no flight toggle,
 * no item use, no fall damage), and the builder wand with its glowing block preview.
 */
public final class LaunchpadListener implements Listener {

    private static final Color GLOW = Color.fromRGB(0x00AAFF);
    private static final Particle.DustOptions PEAK_DUST = new Particle.DustOptions(Color.fromRGB(0x00AAFF), 1.6F);
    private static final Particle.DustOptions LANDING_DUST = new Particle.DustOptions(Color.fromRGB(0x55FF55), 1.6F);

    private final Plugin plugin;
    private final LaunchpadManager manager;

    /** Glow previews: pad name → block → display, only while someone holds that pad's wand. */
    private final Map<String, Map<Launchpad.BlockPos, BlockDisplay>> displays = new HashMap<>();

    /** Pad name → players currently shown that pad's displays. */
    private final Map<String, Set<UUID>> shownTo = new HashMap<>();

    private final BukkitTask previewTask;

    public LaunchpadListener(Plugin plugin, LaunchpadManager manager) {
        this.plugin = plugin;
        this.manager = manager;
        this.previewTask = Bukkit.getScheduler().runTaskTimer(plugin, this::refreshPreviews, 5L, 5L);
    }

    public void disable() {
        previewTask.cancel();
        for (Map<Launchpad.BlockPos, BlockDisplay> pad : displays.values()) {
            pad.values().forEach(BlockDisplay::remove);
        }
        displays.clear();
        shownTo.clear();
    }

    // ------------------------------------------------------------------ Trigger

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (!event.hasChangedPosition()) return;

        Player player = event.getPlayer();
        if (!manager.canLaunch(player)) return;

        Launchpad pad = padUnder(event.getTo());
        if (pad == null) return;

        if (!pad.isReady()) {
            if (player.hasPermission(HubProtectionListener.BUILDER_PERMISSION)) {
                player.sendActionBar(Component.text("Launchpad '" + pad.name()
                        + "' needs a peak and a landing before it works.", NamedTextColor.RED));
            }
            return;
        }

        manager.launch(player, pad);
    }

    /**
     * The pad the player is standing on: either the block their feet are in
     * (carpet, pressure plate, slab) or the block right under them.
     */
    private Launchpad padUnder(Location to) {
        Launchpad pad = manager.padAt(to.getBlock());
        if (pad != null) return pad;

        Block below = to.clone().subtract(0, 0.01, 0).getBlock();
        if (to.getY() - (below.getY() + 1) > 0.1) return null; // in the air above it
        return manager.padAt(below);
    }

    // ------------------------------------------------------------------ Launch guards

    // Double-tapping jump mid-launch would start flying (and the double jump)
    @EventHandler(priority = EventPriority.LOWEST)
    public void onToggleFlight(PlayerToggleFlightEvent event) {
        if (event.isFlying() && manager.isLaunching(event.getPlayer())) event.setCancelled(true);
    }

    // No Ender Bow, menus etc. mid-launch
    @EventHandler(priority = EventPriority.LOWEST)
    public void onLaunchingInteract(PlayerInteractEvent event) {
        if (!manager.isLaunching(event.getPlayer())) return;
        event.setUseItemInHand(Event.Result.DENY);
        event.setUseInteractedBlock(Event.Result.DENY);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onFall(EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.FALL) return;
        if (event.getEntity() instanceof Player player && manager.isFallProtected(player)) {
            event.setCancelled(true);
        }
    }

    // Any teleport (pearl, /spawn, server send) cancels the launch
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        manager.stop(event.getPlayer(), false);
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        manager.stop(event.getPlayer(), false);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        manager.forget(player);
        for (Set<UUID> viewers : shownTo.values()) viewers.remove(player.getUniqueId());
    }

    // ------------------------------------------------------------------ Wand

    @EventHandler(priority = EventPriority.LOWEST)
    public void onWandClick(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;

        String name = LaunchpadWand.padName(plugin, event.getItem());
        if (name == null) return;

        // Never let the wand break or use anything
        event.setCancelled(true);

        Player player = event.getPlayer();
        Block block = event.getClickedBlock();
        if (block == null) return;
        if (!player.hasPermission(HubProtectionListener.BUILDER_PERMISSION)) return;

        Launchpad pad = manager.get(name);
        if (pad == null) {
            player.sendMessage(error("Launchpad '" + name + "' no longer exists."));
            return;
        }
        if (!block.getWorld().getName().equals(pad.world())) {
            player.sendMessage(error("Launchpad '" + name + "' is in world " + pad.world() + "."));
            return;
        }

        Launchpad.BlockPos pos = Launchpad.BlockPos.of(block);

        if (event.getAction() == Action.LEFT_CLICK_BLOCK) {
            Launchpad owner = manager.padAt(block);
            if (owner == pad) {
                player.sendActionBar(Component.text("Already part of " + pad.name() + ".", NamedTextColor.GRAY));
                return;
            }
            if (owner != null) {
                player.sendMessage(error("That block belongs to launchpad '" + owner.name() + "'."));
                return;
            }
            pad.blocks().add(pos);
            manager.save();
            player.sendActionBar(Component.text("Added block to " + pad.name()
                    + " (" + pad.blocks().size() + " blocks)", NamedTextColor.GREEN));
        } else if (event.getAction() == Action.RIGHT_CLICK_BLOCK) {
            if (!pad.blocks().remove(pos)) {
                player.sendActionBar(Component.text("Not part of " + pad.name() + ".", NamedTextColor.GRAY));
                return;
            }
            manager.save();
            player.sendActionBar(Component.text("Removed block from " + pad.name()
                    + " (" + pad.blocks().size() + " blocks)", NamedTextColor.RED));
        } else {
            return;
        }

        refreshPreviews();
    }

    // Creative left-click can still break blocks; the wand never should
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onWandBreak(BlockBreakEvent event) {
        if (LaunchpadWand.padName(plugin, event.getPlayer().getInventory().getItemInMainHand()) != null) {
            event.setCancelled(true);
        }
    }

    private static Component error(String text) {
        return Messages.PREFIX.append(Component.text(text, NamedTextColor.RED));
    }

    // ------------------------------------------------------------------ Glow preview

    /** Shows each pad's blocks (glowing) and peak/landing markers to players holding its wand. */
    private void refreshPreviews() {
        Map<String, Set<Player>> viewers = new HashMap<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!player.hasPermission(HubProtectionListener.BUILDER_PERMISSION)) continue;

            String name = LaunchpadWand.padName(plugin, player.getInventory().getItemInMainHand());
            if (name == null) name = LaunchpadWand.padName(plugin, player.getInventory().getItemInOffHand());
            if (name == null) continue;

            Launchpad pad = manager.get(name);
            if (pad == null || !player.getWorld().getName().equals(pad.world())) continue;
            viewers.computeIfAbsent(name, k -> new HashSet<>()).add(player);
        }

        // Pads nobody is looking at (or deleted pads): drop their displays
        Iterator<Map.Entry<String, Map<Launchpad.BlockPos, BlockDisplay>>> it = displays.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, Map<Launchpad.BlockPos, BlockDisplay>> entry = it.next();
            if (!viewers.containsKey(entry.getKey())) {
                entry.getValue().values().forEach(BlockDisplay::remove);
                shownTo.remove(entry.getKey());
                it.remove();
            }
        }

        for (Map.Entry<String, Set<Player>> entry : viewers.entrySet()) {
            Launchpad pad = manager.get(entry.getKey());
            World world = Bukkit.getWorld(pad.world());
            if (world == null) continue;

            refreshPad(pad, world, entry.getValue());

            for (Player viewer : entry.getValue()) {
                drawMarker(viewer, pad.peak(), PEAK_DUST);
                drawMarker(viewer, pad.landing(), LANDING_DUST);
            }
        }
    }

    private void refreshPad(Launchpad pad, World world, Set<Player> viewers) {
        Map<Launchpad.BlockPos, BlockDisplay> padDisplays = displays.computeIfAbsent(pad.name(), k -> new HashMap<>());
        Set<UUID> shown = shownTo.computeIfAbsent(pad.name(), k -> new HashSet<>());

        // Hide from players who stopped holding the wand
        Set<UUID> viewerIds = new HashSet<>();
        for (Player viewer : viewers) viewerIds.add(viewer.getUniqueId());
        for (UUID id : new HashSet<>(shown)) {
            if (viewerIds.contains(id)) continue;
            Player old = Bukkit.getPlayer(id);
            if (old != null) padDisplays.values().forEach(display -> old.hideEntity(plugin, display));
            shown.remove(id);
        }

        // Blocks removed from the pad
        padDisplays.entrySet().removeIf(entry -> {
            if (pad.blocks().contains(entry.getKey())) return false;
            entry.getValue().remove();
            return true;
        });

        // Blocks added, changed, or whose display was unloaded with its chunk
        for (Launchpad.BlockPos pos : pad.blocks()) {
            if (!world.isChunkLoaded(pos.x() >> 4, pos.z() >> 4)) continue;

            BlockData data = previewData(world.getBlockAt(pos.x(), pos.y(), pos.z()));
            BlockDisplay display = padDisplays.get(pos);

            if (display != null && display.isValid()) {
                if (!display.getBlock().equals(data)) display.setBlock(data);
                continue;
            }

            BlockDisplay spawned = spawnDisplay(world, pos, data);
            padDisplays.put(pos, spawned);
            // New displays start hidden; show to everyone already seeing this pad
            for (UUID id : shown) {
                Player player = Bukkit.getPlayer(id);
                if (player != null) player.showEntity(plugin, spawned);
            }
        }

        // Show to new viewers
        for (Player viewer : viewers) {
            if (shown.add(viewer.getUniqueId())) {
                padDisplays.values().forEach(display -> viewer.showEntity(plugin, display));
            }
        }
    }

    /** Air/passable pad blocks still get a visible outline. */
    private static BlockData previewData(Block block) {
        return block.getType().isAir() ? Material.LIGHT_BLUE_STAINED_GLASS.createBlockData() : block.getBlockData();
    }

    private BlockDisplay spawnDisplay(World world, Launchpad.BlockPos pos, BlockData data) {
        Location location = new Location(world, pos.x(), pos.y(), pos.z());
        return world.spawn(location, BlockDisplay.class, display -> {
            display.setPersistent(false);
            display.setVisibleByDefault(false);
            display.setBlock(data);
            display.setGlowing(true);
            display.setGlowColorOverride(GLOW);
            display.setBrightness(new Display.Brightness(15, 15));
            // Slightly bigger than the block so it isn't hidden inside it
            display.setTransformation(new Transformation(
                    new Vector3f(-0.002F, -0.002F, -0.002F),
                    new AxisAngle4f(),
                    new Vector3f(1.004F, 1.004F, 1.004F),
                    new AxisAngle4f()));
        });
    }

    private static void drawMarker(Player viewer, Vector point, Particle.DustOptions dust) {
        if (point == null) return;
        Location at = point.toLocation(viewer.getWorld());
        for (double y = 0; y <= 1.8; y += 0.3) {
            viewer.spawnParticle(Particle.DUST, at.clone().add(0, y, 0), 1, 0, 0, 0, 0, dust);
        }
    }
}
