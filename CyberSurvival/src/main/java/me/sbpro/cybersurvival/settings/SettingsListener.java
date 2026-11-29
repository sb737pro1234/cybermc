package me.sbpro.cybersurvival.settings;

import me.sbpro.cybersurvival.CyberSurvival;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class SettingsListener implements Listener {

    private final CyberSurvival plugin;

    public SettingsListener(CyberSurvival plugin) {
        this.plugin = plugin;
    }

    // Ender chest / crafting table opened from /settings: closing it goes back to the menu
    @EventHandler(priority = EventPriority.MONITOR)
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) {
            return;
        }

        switch (event.getReason()) {
            // Swapping to another inventory (e.g. a menu inside it) keeps the flag
            case OPEN_NEW -> {
            }
            case PLAYER -> {
                if (SettingsMenu.consumeReturnToSettings(player.getUniqueId())) {
                    SettingsMenu.open(plugin, player);
                }
            }
            // Death, teleport, plugin close, ...: don't pop the menu up
            default -> SettingsMenu.clearReturnToSettings(player.getUniqueId());
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        SettingsMenu.clearReturnToSettings(event.getPlayer().getUniqueId());
    }
}
