package me.sbpro.cyberstaff.freeze;

import me.sbpro.cyberstaff.CyberStaff;
import me.sbpro.cyberstaff.Messages;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Staff freeze (/freeze, /freezeall).
 *
 * Frozen players can't move (looking around is fine), build, interact, attack, use their inventory,
 * drop/pick up items, teleport or use non-staff commands, and can't be hurt. They can still chat.
 *
 * Not saved: a freeze lasts until a staff member unfreezes them or the server restarts.
 * Leaving and rejoining does not unfreeze.
 */
public final class FreezeManager {

    public static final String PERMISSION = "cyber.staff.freeze";
    public static final String PERMISSION_ALL = "cyber.staff.freeze.all";

    /** Titles are resent every second, so they stay up until the player is unfrozen. */
    private static final Title.Times TITLE_TIMES = Title.Times.times(Duration.ZERO, Duration.ofSeconds(2), Duration.ZERO);

    private final CyberStaff plugin;

    /** Frozen player -> name of the staff member who froze them. */
    private final Map<UUID, String> frozen = new HashMap<>();

    private BukkitTask titleTask;

    public FreezeManager(CyberStaff plugin) {
        this.plugin = plugin;
    }

    public void start() {
        titleTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Map.Entry<UUID, String> entry : frozen.entrySet()) {
                Player player = Bukkit.getPlayer(entry.getKey());
                if (player != null) {
                    showTitle(player, entry.getValue());
                }
            }
        }, 0L, 20L);
    }

    public void shutdown() {
        if (titleTask != null) {
            titleTask.cancel();
        }
        for (UUID uuid : frozen.keySet()) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                player.clearTitle();
            }
        }
        frozen.clear();
    }

    public boolean isFrozen(Player player) {
        return frozen.containsKey(player.getUniqueId());
    }

    public void freeze(Player player, String staffName) {
        frozen.put(player.getUniqueId(), staffName);
        player.leaveVehicle();
        player.closeInventory();
        showTitle(player, staffName);
    }

    public void unfreeze(Player player) {
        frozen.remove(player.getUniqueId());
        player.clearTitle();
    }

    /** Shows the title again straight away (e.g. after rejoining). */
    void refreshTitle(Player player) {
        String staffName = frozen.get(player.getUniqueId());
        if (staffName != null) {
            showTitle(player, staffName);
        }
    }

    private static void showTitle(Player player, String staffName) {
        player.showTitle(Title.title(Messages.FREEZE_TITLE, Messages.freezeSubtitle(staffName), TITLE_TIMES));
    }
}
