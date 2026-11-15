package me.sbpro.cyberplaytime.placeholder;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import me.sbpro.cyberplaytime.CyberPlaytime;
import me.sbpro.cyberplaytime.util.PlaytimeFormatter;
import org.bukkit.OfflinePlayer;
import org.bukkit.Statistic;

/** PlaceholderAPI expansion for %cyberplaytime_...% placeholders. */
public final class PlaytimePlaceholderExpansion extends PlaceholderExpansion {

    private final CyberPlaytime plugin;

    public PlaytimePlaceholderExpansion(CyberPlaytime plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getIdentifier() {
        return "cyberplaytime";
    }

    @Override
    public String getAuthor() {
        return "Cyber";
    }

    @Override
    public String getVersion() {
        return plugin.getPluginMeta().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, String params) {

        // %cyberplaytime_formatted%
        if (params.equalsIgnoreCase("formatted")) {
            if (player == null) {
                return "0m";
            }
            // PLAY_ONE_MINUTE is actually total ticks played
            return PlaytimeFormatter.formatShort(player.getStatistic(Statistic.PLAY_ONE_MINUTE));
        }

        return null;
    }
}
