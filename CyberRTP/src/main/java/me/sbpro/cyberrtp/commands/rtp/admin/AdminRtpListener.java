package me.sbpro.cyberrtp.commands.rtp.admin;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import me.sbpro.cyberrtp.CyberRTP;
import me.sbpro.cyberrtp.Messages;
import me.sbpro.cyberrtp.config.AdminSetting;
import me.sbpro.cyberrtp.config.DimensionSettings;
import me.sbpro.cyberrtp.config.RtpDimension;

/** Clicks in the /rtp admin menu and the chat prompt for typing new values. */
public class AdminRtpListener implements Listener {

    private final CyberRTP plugin;
    // Read from the async chat thread
    private final Map<UUID, PendingInput> pendingInputs = new ConcurrentHashMap<>();

    public AdminRtpListener(CyberRTP plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder(false) instanceof AdminRtpMenuHolder)) {
            return;
        }
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player) || event.getClickedInventory() != event.getView().getTopInventory()) {
            return;
        }
        int slot = event.getSlot();
        RtpDimension dimension = AdminRtpMenuHolder.dimensionAt(slot);
        if (dimension == null) {
            return;
        }
        DimensionSettings settings = plugin.configManager().settings(dimension);

        // Toggle
        if (slot % 9 == AdminRtpMenuHolder.TOGGLE_COLUMN) {
            settings.enabled(!settings.enabled());
            plugin.configManager().saveDimension(dimension);
            player.sendMessage(Messages.dimensionToggled(dimension, settings.enabled()));
            plugin.openAdmin(player);
            return;
        }

        // Edit a bound
        AdminSetting setting = AdminRtpMenuHolder.settingAt(slot);
        if (setting != null) {
            pendingInputs.put(player.getUniqueId(), new PendingInput(dimension, setting));
            player.closeInventory();
            player.sendMessage(Messages.enterValue(dimension, setting, settings.value(setting)));
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder(false) instanceof AdminRtpMenuHolder) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        PendingInput pending = pendingInputs.remove(player.getUniqueId());
        if (pending == null) {
            return;
        }
        event.setCancelled(true);
        String message = PlainTextComponentSerializer.plainText().serialize(event.originalMessage()).trim();
        plugin.getServer().getScheduler().runTask(plugin, () -> saveInput(player, pending, message));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        pendingInputs.remove(event.getPlayer().getUniqueId());
    }

    private void saveInput(Player player, PendingInput pending, String message) {
        if (!player.isOnline()) {
            return;
        }
        if (message.equalsIgnoreCase("cancel")) {
            player.sendMessage(Messages.EDIT_CANCELLED);
            return;
        }

        int value;
        try {
            value = Integer.parseInt(message);
        } catch (NumberFormatException exception) {
            player.sendMessage(Messages.INVALID_NUMBER);
            return;
        }

        plugin.configManager().settings(pending.dimension()).value(pending.setting(), value);
        plugin.configManager().saveDimension(pending.dimension());
        player.sendMessage(Messages.valueSaved(pending.dimension(), pending.setting(), value));
        plugin.openAdmin(player);
    }

    private record PendingInput(RtpDimension dimension, AdminSetting setting) {
    }
}
