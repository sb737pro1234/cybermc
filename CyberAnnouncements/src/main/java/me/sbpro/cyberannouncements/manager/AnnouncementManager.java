package me.sbpro.cyberannouncements.manager;

import me.sbpro.cyberannouncements.CyberAnnouncements;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class AnnouncementManager {

    private final CyberAnnouncements plugin;

    // Announcement texts are admin-written config data using "&" colour codes, so they are
    // deserialised from legacy format at this boundary.
    private final LegacyComponentSerializer serializer =
            LegacyComponentSerializer.builder()
                    .character('&')
                    .hexColors()
                    .build();

    private List<String> announcements = new ArrayList<>();
    private int interval;
    private int currentAnnouncement;

    private BukkitTask task;

    private final File announcementsFile;

    public AnnouncementManager(CyberAnnouncements plugin) {
        this.plugin = plugin;
        this.announcementsFile = new File(plugin.getDataFolder(), "announcements.yml");

        if (!announcementsFile.exists()) {
            plugin.saveResource("announcements.yml", false);
        }
        load();
    }

    /** Reads interval + announcement list from announcements.yml and restarts the rotation at the first one. */
    public void load() {
        FileConfiguration announcementsConfig = YamlConfiguration.loadConfiguration(announcementsFile);

        interval = announcementsConfig.getInt("interval", 900);

        if (interval < 1) {
            plugin.getLogger().warning(
                    "The announcement interval must be at least 1 second."
            );

            interval = 900;
        }

        announcements = announcementsConfig.getStringList("announcements");

        currentAnnouncement = 0;

        plugin.getLogger().info(
                "Loaded " + announcements.size() + " announcement(s)."
        );

        plugin.getLogger().info(
                "Announcement interval: " + interval + " seconds."
        );
    }

    public void start() {
        stop();

        if (announcements.isEmpty()) {
            plugin.getLogger().warning(
                    "No announcements have been configured."
            );
            return;
        }

        long intervalTicks = interval * 20L;

        /*
         * The first announcement is deliberately delayed by the
         * configured interval.
         *
         * Example:
         * interval: 900
         *
         * Server starts
         *     ↓
         * 15 minutes
         *     ↓
         * Announcement 1
         *     ↓
         * 15 minutes
         *     ↓
         * Announcement 2
         */

        task = Bukkit.getScheduler().runTaskTimer(
                plugin,
                this::sendNextAnnouncement,
                intervalTicks,
                intervalTicks
        );
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    public void reload() {
        stop();

        load();

        start();
    }

    private void sendNextAnnouncement() {
        if (announcements.isEmpty()) {
            return;
        }

        if (currentAnnouncement >= announcements.size()) {
            currentAnnouncement = 0;
        }

        Component component = serializer.deserialize(announcements.get(currentAnnouncement));
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.sendMessage(component);
        }

        currentAnnouncement = (currentAnnouncement + 1) % announcements.size();
    }

    public int getInterval() {
        return interval;
    }

    public int getAnnouncementCount() {
        return announcements.size();
    }
}