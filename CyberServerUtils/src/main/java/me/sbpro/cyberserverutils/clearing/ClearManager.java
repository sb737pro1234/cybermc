package me.sbpro.cyberserverutils.clearing;

import net.kyori.adventure.text.Component;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Boat;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;

import me.sbpro.cyberserverutils.CyberServerUtils;
import me.sbpro.cyberserverutils.Messages;

/** Runs the clear countdown (adaptive interval + MSPT gate), warns players and removes unprotected entities. */
public final class ClearManager {

    public static final String BYPASS_PERMISSION = "cyber.clearlag.bypass";

    private final CyberServerUtils plugin;
    private final NamespacedKey bredKey;

    // Present on the player = that notification is turned off. CyberSurvival's /settings uses the same keys.
    private final NamespacedKey chatOffKey;
    private final NamespacedKey actionBarOffKey;

    private ClearSettings settings;
    private BukkitTask task;
    private int remaining;
    private int activeInterval;
    private int sampledMetric = -1;

    // Performance gate
    private long breachedSince = -1;
    private double currentMspt = -1;
    private boolean gateBlocking;

    public ClearManager(CyberServerUtils plugin) {
        this.plugin = plugin;
        this.bredKey = new NamespacedKey(plugin, "bred");
        this.chatOffKey = new NamespacedKey(plugin, "clear_chat_off");
        this.actionBarOffKey = new NamespacedKey(plugin, "clear_actionbar_off");
    }

    /** (Re)loads the settings and restarts the countdown. Does nothing else if the module is disabled. */
    public void start() {
        stop();
        settings = ClearSettings.load(plugin.getConfig(), plugin.getLogger());
        breachedSince = -1;
        updateGate();
        if (!settings.enabled()) {
            return;
        }
        remaining = nextInterval();
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    private void tick() {
        updateGate();
        remaining = Math.max(0, remaining - 1);

        if (remaining > 0) {
            warn(remaining);
            return;
        }

        // Held at 0 until the server has been lagging for long enough
        if (gateBlocking) {
            return;
        }

        broadcastComplete(clear().total());
        remaining = nextInterval();
        if (settings.freeze() > 0) {
            Bukkit.getOnlinePlayers().forEach(Player::clearTitle);
        }
    }

    /** Within drop-lock seconds of the clear (not while held at 0 by the performance gate). */
    public boolean dropLocked() {
        return running() && remaining > 0 && remaining <= settings.dropLock();
    }

    /** Within the last freeze seconds of the clear. */
    public boolean frozen() {
        return running() && remaining > 0 && remaining <= settings.freeze();
    }

    /**
     * Chat at chat-warnings, action bar at action-bar-warnings and every second from countdown-from down
     * (resent each second, so it stays up). Players can turn either off in /settings.
     */
    private void warn(int seconds) {
        boolean chat = settings.chatWarnings().contains(seconds);
        boolean listedBar = settings.actionBarWarnings().contains(seconds);
        boolean bar = listedBar || seconds <= settings.countdownFrom();
        boolean freezeTitle = seconds <= settings.freeze();
        if (!chat && !bar && !freezeTitle) {
            return;
        }

        boolean sound = settings.sound() && (chat || listedBar);
        Component message = Messages.clearWarning(seconds);
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (freezeTitle && !player.hasPermission(BYPASS_PERMISSION)) {
                player.showTitle(Messages.freezeTitle(seconds));
            }
            boolean sentChat = chat && chatEnabled(player);
            boolean sentBar = bar && actionBarEnabled(player);
            if (sentChat) {
                player.sendMessage(message);
            }
            if (sentBar) {
                player.sendActionBar(message);
            }
            if (sound && (sentChat || sentBar)) {
                player.playSound(Messages.SOUND_CLEAR_WARNING);
            }
        }
    }

    /** Shown on the action bar of everyone who has it enabled (also used by /clearlag now). */
    public void broadcastComplete(int cleared) {
        Component message = Messages.clearComplete(cleared);
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (actionBarEnabled(player)) {
                player.sendActionBar(message);
            }
        }
    }

    // ---------------------------------------------------------------
    // Per-player toggles (stored on the player, changed from CyberSurvival's /settings)
    // ---------------------------------------------------------------

    public boolean chatEnabled(Player player) {
        return !player.getPersistentDataContainer().has(chatOffKey);
    }

    public boolean actionBarEnabled(Player player) {
        return !player.getPersistentDataContainer().has(actionBarOffKey);
    }

    /** Picks the next interval (adaptive tiers or the base interval). */
    private int nextInterval() {
        if (!settings.adaptive()) {
            sampledMetric = -1;
            activeInterval = settings.interval();
            return activeInterval;
        }
        sampledMetric = switch (settings.metric()) {
            case ENTITY_COUNT -> loadedEntities();
            case PLAYER_COUNT -> Bukkit.getOnlinePlayers().size();
        };
        activeInterval = settings.intervalFor(sampledMetric);
        return activeInterval;
    }

    private void updateGate() {
        if (!settings.gate()) {
            gateBlocking = false;
            currentMspt = -1;
            return;
        }

        currentMspt = Bukkit.getAverageTickTime();
        long now = System.currentTimeMillis();
        if (currentMspt >= settings.msptThreshold()) {
            if (breachedSince < 0) {
                breachedSince = now;
            }
        } else {
            breachedSince = -1;
        }
        gateBlocking = sustainedSeconds() < settings.sustainedSeconds() || breachedSince < 0;
    }

    /** Removes every unprotected entity in the configured worlds. Cleared items go to /lostitems. */
    public EntityCounts clear() {
        long start = System.nanoTime();
        EntityCounts cleared = new EntityCounts();
        int skipped = 0;

        for (World world : Bukkit.getWorlds()) {
            if (!trackedWorld(world)) {
                continue;
            }
            for (Entity entity : world.getEntities()) {
                if (!entity.isValid()) {
                    continue;
                }
                if (isProtected(entity)) {
                    skipped++;
                    continue;
                }
                if (entity instanceof Item item) {
                    plugin.lostItems().add(item);
                }
                entity.remove();
                cleared.add(entity.getType());
            }
        }

        if (settings.console()) {
            long took = (System.nanoTime() - start) / 1_000_000L;
            plugin.getLogger().info("Cleared " + cleared.total() + " entities (" + skipped + " protected) in " + took + "ms. "
                    + Messages.plainBreakdown(cleared));
        }
        return cleared;
    }

    private boolean isProtected(Entity entity) {
        ClearSettings.Protection protect = settings.protect();

        if (entity instanceof Player) {
            return true;
        }
        for (String tag : entity.getScoreboardTags()) {
            if (protect.tags().contains(tag)) {
                return true;
            }
        }
        // Mythic mobs follow their own toggle, even if they are whitelisted
        if (isMythicMob(entity)) {
            return protect.mythicMobs();
        }
        if (protect.showcases() && entity.hasMetadata("ModernShowcase")) {
            return true;
        }
        if (protect.mobsInBoats() && entity.getVehicle() instanceof Boat) {
            return true;
        }
        if (protect.named()) {
            if (entity.customName() != null) {
                return true;
            }
            if (entity instanceof Item item && item.getItemStack().hasItemMeta()
                    && item.getItemStack().getItemMeta().hasDisplayName()) {
                return true;
            }
        }
        if (protect.tamed() && entity instanceof Tameable tameable && tameable.isTamed()) {
            return true;
        }
        if (protect.bredMobs() && entity.getPersistentDataContainer().has(bredKey, PersistentDataType.BYTE)) {
            return true;
        }
        if (protect.pets() && (entity.hasMetadata("Pet") || entity.hasMetadata("isPet") || entity.hasMetadata("MyPet"))) {
            return true;
        }
        if (protect.npcs() && entity.hasMetadata("NPC")) {
            return true;
        }
        if (entity instanceof Item item) {
            Material type = item.getItemStack().getType();
            if (protect.playerHeads() && type == Material.PLAYER_HEAD) {
                return true;
            }
            if (settings.itemWhitelist().contains(type.name())) {
                return true;
            }
        }
        if (protect.armored() && entity instanceof LivingEntity living && hasArmor(living)) {
            return true;
        }
        if (settings.whitelist().contains(entity.getType().name())) {
            return true;
        }
        return protect.allMobs() && entity instanceof LivingEntity;
    }

    private static boolean isMythicMob(Entity entity) {
        if (entity.hasMetadata("MythicMob")) {
            return true;
        }
        for (NamespacedKey key : entity.getPersistentDataContainer().getKeys()) {
            if (key.getNamespace().equalsIgnoreCase("mythicmobs")) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasArmor(LivingEntity living) {
        EntityEquipment equipment = living.getEquipment();
        if (equipment == null) {
            return false;
        }
        for (ItemStack armor : equipment.getArmorContents()) {
            if (armor != null && !armor.getType().isAir()) {
                return true;
            }
        }
        return false;
    }

    private boolean trackedWorld(World world) {
        return settings.worlds().isEmpty() || settings.worlds().contains(world.getName());
    }

    private int loadedEntities() {
        int total = 0;
        for (World world : Bukkit.getWorlds()) {
            if (trackedWorld(world)) {
                total += world.getEntityCount();
            }
        }
        return total;
    }

    // ---------------------------------------------------------------
    // Status (/clearlag, /clearlag status)
    // ---------------------------------------------------------------

    public boolean running() {
        return task != null;
    }

    /** Seconds until the next clear, or -1 when entity clearing is disabled. */
    public int remaining() {
        return running() ? remaining : -1;
    }

    public int activeInterval() {
        return activeInterval;
    }

    public int sampledMetric() {
        return sampledMetric;
    }

    public double currentMspt() {
        return currentMspt;
    }

    public boolean gateBlocking() {
        return gateBlocking;
    }

    public int sustainedSeconds() {
        return breachedSince < 0 ? 0 : (int) ((System.currentTimeMillis() - breachedSince) / 1000L);
    }

    public ClearSettings settings() {
        return settings;
    }

    public NamespacedKey bredKey() {
        return bredKey;
    }
}
