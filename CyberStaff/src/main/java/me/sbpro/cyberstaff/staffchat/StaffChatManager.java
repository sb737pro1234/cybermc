package me.sbpro.cyberstaff.staffchat;

import io.papermc.paper.event.player.AsyncChatEvent;
import me.sbpro.cyberstaff.Messages;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import me.sbpro.cyberstaff.CyberStaff;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class StaffChatManager {

    private static final TextColor STAFF_BLUE =
            TextColor.color(0x2979FF);

    private static final String STAFF_CHAT_NAME =
            "STAFF CHAT";

    private final CyberStaff plugin;

    private final Set<UUID> enabled =
            ConcurrentHashMap.newKeySet();

    private BukkitTask actionBarTask;

    /** Shown while staff chat is on (stacks with the STAFF MODE / VANISHED bars). */
    private final net.kyori.adventure.bossbar.BossBar bossBar = net.kyori.adventure.bossbar.BossBar.bossBar(
            Messages.STAFF_CHAT_BOSSBAR, 1f,
            net.kyori.adventure.bossbar.BossBar.Color.GREEN,
            net.kyori.adventure.bossbar.BossBar.Overlay.PROGRESS);

    public StaffChatManager(
            CyberStaff plugin
    ) {
        this.plugin = plugin;
    }

    public void start() {

        /*
         * Forget players who left (the STAFF CHAT boss bar
         * is shown/hidden when toggling).
         */
        actionBarTask =
                Bukkit.getScheduler().runTaskTimer(
                        plugin,
                        () -> {

                            for (UUID uuid : enabled) {

                                Player player =
                                        Bukkit.getPlayer(uuid);

                                if (player == null
                                        || !player.isOnline()) {

                                    enabled.remove(uuid);
                                    continue;
                                }

                            }
                        },
                        0L,
                        20L
                );
    }

    public void stop() {

        if (actionBarTask != null) {
            actionBarTask.cancel();
            actionBarTask = null;
        }

        for (UUID uuid : enabled) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                player.hideBossBar(bossBar);
            }
        }
        enabled.clear();
    }

    public boolean isEnabled(
            Player player
    ) {

        return enabled.contains(
                player.getUniqueId()
        );
    }

    public boolean isEnabled(
            UUID uuid
    ) {

        return enabled.contains(uuid);
    }

    public void toggle(
            Player player
    ) {

        UUID uuid =
                player.getUniqueId();

        if (enabled.contains(uuid)) {

            enabled.remove(uuid);
            player.hideBossBar(bossBar);

        } else {

            enabled.add(uuid);
            player.showBossBar(bossBar);
        }
    }

    public void disable(
            Player player
    ) {

        enabled.remove(
                player.getUniqueId()
        );
        player.hideBossBar(bossBar);
    }

    public void disable(
            UUID uuid
    ) {

        enabled.remove(uuid);
    }

    public void sendStaffChat(
            AsyncChatEvent event
    ) {

        Player sender =
                event.getPlayer();

        Component message =
                staffChatMessage(
                        sender,
                        event.message()
                );

        /*
         * AsyncChatEvent can run asynchronously, so
         * send the actual player messages on the main thread.
         */
        Bukkit.getScheduler().runTask(
                plugin,
                () -> {

                    for (Player player :
                            Bukkit.getOnlinePlayers()) {

                        if (!player.hasPermission(
                                "cyber.staff.chat"
                        )) {

                            continue;
                        }

                        player.sendMessage(message);
                    }
                }
        );
    }

    private Component staffChatMessage(
            Player player,
            Component message
    ) {

        return Component.text(
                        STAFF_CHAT_NAME,
                        STAFF_BLUE
                )
                .decorate(
                        net.kyori.adventure.text.format.TextDecoration.BOLD
                )
                .append(
                        Messages.MESSAGE_5
                )
                .append(
                        player.displayName()
                )
                .append(
                        Messages.MESSAGE_6
                )
                .append(
                        message
                );
    }

    private Component actionBar() {

        return Component.text(
                        "STAFF CHAT IS ENABLED",
                        STAFF_BLUE
                )
                .decorate(
                        net.kyori.adventure.text.format.TextDecoration.BOLD
                );
    }
}