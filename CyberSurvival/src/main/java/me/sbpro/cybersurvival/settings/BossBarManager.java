package me.sbpro.cybersurvival.settings;

import me.sbpro.cybersurvival.CyberSurvival;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.UUID;

/** The server-address bossbar. Enabled by default. */
public class BossBarManager {

    private static final String KEY = "bossbar";
    private static final String TITLE = "ᴄʏʙᴇʀᴍᴄ.ᴍʏ.ᴘᴇʙʙʟᴇ.ʜᴏѕᴛ";

    private final SettingsStorage storage;

    // One bossbar instance shared by every viewer.
    private final BossBar bossBar = BossBar.bossBar(
            Component.text(TITLE), 1.0f, BossBar.Color.BLUE, BossBar.Overlay.PROGRESS);

    public BossBarManager(CyberSurvival plugin) {
        this.storage = plugin.getSettingsStorage();
    }

    public boolean isBossBarEnabled(UUID uuid) {
        return storage.isEnabled(uuid, KEY, true);
    }

    public void enableBossBar(Player player) {
        player.showBossBar(bossBar);
        storage.setEnabled(player.getUniqueId(), KEY, true);
    }

    public void disableBossBar(Player player) {
        player.hideBossBar(bossBar);
        storage.setEnabled(player.getUniqueId(), KEY, false);
    }

    public void toggleBossBar(Player player) {
        if (isBossBarEnabled(player.getUniqueId())) {
            disableBossBar(player);
        } else {
            enableBossBar(player);
        }
    }

    /** Shows or hides the bar according to the saved preference (used on join). */
    public void applySavedState(Player player) {
        if (isBossBarEnabled(player.getUniqueId())) {
            player.showBossBar(bossBar);
        } else {
            player.hideBossBar(bossBar);
        }
    }

    /** Removes the bar from everyone (used on plugin disable). */
    public void hideAll() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.hideBossBar(bossBar);
        }
    }
}
