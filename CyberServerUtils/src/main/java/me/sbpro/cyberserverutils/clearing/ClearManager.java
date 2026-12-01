package me.sbpro.cyberserverutils.clearing;

import net.kyori.adventure.text.Component;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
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

/** Runs the clear countdown, warns players and removes unprotected entities. */
public final class ClearManager {

    // Only skips the drop lock; the freeze applies to everyone
    public static final String BYPASS_PERMISSION = "cyber.clearlag.bypass";

    // /clearlag now jumps the countdown to this
    public static final int CLEAR_NOW_SECONDS = 10;

    private final CyberServerUtils plugin;
    private final NamespacedKey bredKey;

    // Present on the player = that notification is turned off. CyberSurvival's /settings uses the same keys.
    private final NamespacedKey chatOffKey;
    private final NamespacedKey actionBarOffKey;

    private ClearSettings settings;
    private BukkitTask task;
    private int remaining;
    // Who ran /clearlag now (gets the result when the countdown ends)
    private CommandSender manualRequester;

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
        if (!settings.enabled()) {
            return;
        }
        remaining = settings.interval();
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L);
    }

    public void stop() {
        manualRequester = null;
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    private void tick() {
        remaining = Math.max(0, remaining - 1);

        if (remaining > 0) {
            warn(remaining, false);
            return;
        }

        long start = System.currentTimeMillis();
        EntityCounts cleared = clear();
        broadcastComplete(cleared.total());
        tellRequester(cleared, System.currentTimeMillis() - start);
        remaining = settings.interval();
        if (settings.freeze() > 0) {
            Bukkit.getOnlinePlayers().forEach(Player::clearTitle);
        }
    }

    /**
     * /clearlag now: jumps the countdown straight to 10 seconds, then it carries on like a normal clear
     * (same warnings, drop lock and freeze). False if the clear is already 10 seconds or less away.
     */
    public boolean clearSoon(CommandSender requester) {
        if (!running() || remaining <= CLEAR_NOW_SECONDS) {
            return false;
        }
        remaining = CLEAR_NOW_SECONDS;
        manualRequester = requester;
        // Restart the timer so the next second is a full second away
        task.cancel();
        // Chat too, since the normal 15s chat warning was skipped
        warn(remaining, true);
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L);
        return true;
    }

    /** Sends the cleared count + breakdown to whoever ran /clearlag now. */
    private void tellRequester(EntityCounts cleared, long millis) {
        CommandSender requester = manualRequester;
        manualRequester = null;
        if (requester == null || requester instanceof Player player && !player.isOnline()) {
            return;
        }
        requester.sendMessage(Messages.clearedManually(cleared.total(), millis));
        if (cleared.total() > 0) {
            requester.sendMessage(Messages.breakdown(cleared));
        }
    }

    /** Within drop-lock seconds of the clear. */
    public boolean dropLocked() {
        return running() && remaining > 0 && remaining <= settings.dropLock();
    }

    /** Within the last freeze seconds of the clear. */
    public boolean frozen() {
        return running() && remaining > 0 && remaining <= settings.freeze();
    }

    /**
     * Chat at 60s and 15s, action bar at 60s and 30s, then every second from 15s down
     * (resent each second, so it stays up). Players can turn either off in /settings.
     */
    private void warn(int seconds, boolean forceChat) {
        boolean chat = forceChat || ClearSettings.CHAT_WARNINGS.contains(seconds);
        boolean listedBar = ClearSettings.ACTION_BAR_WARNINGS.contains(seconds);
        boolean bar = listedBar || seconds <= ClearSettings.COUNTDOWN_FROM;
        boolean freezeTitle = seconds <= settings.freeze();
        if (!chat && !bar && !freezeTitle) {
            return;
        }

        boolean sound = settings.sound() && (chat || listedBar);
        Component message = Messages.clearWarning(seconds);
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (freezeTitle) {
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

    public ClearSettings settings() {
        return settings;
    }

    public NamespacedKey bredKey() {
        return bredKey;
    }
}
