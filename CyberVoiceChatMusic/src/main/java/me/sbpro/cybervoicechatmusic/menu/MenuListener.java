package me.sbpro.cybervoicechatmusic.menu;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import me.sbpro.cybervoicechatmusic.CyberVoiceChatMusic;
import me.sbpro.cybervoicechatmusic.Messages;

/** Clicks in the music menus, and chat prompts for pasting links (anvils are too short for most links). */
public class MenuListener implements Listener {

    private final CyberVoiceChatMusic plugin;
    // Read from the async chat thread
    private final Map<UUID, Consumer<String>> prompts = new ConcurrentHashMap<>();

    public MenuListener(CyberVoiceChatMusic plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder(false) instanceof MusicMenu menu)) {
            return;
        }
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player) || event.getClickedInventory() != event.getView().getTopInventory()) {
            return;
        }
        menu.click(player, event.getSlot(), event.getClick());
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder(false) instanceof MusicMenu) {
            event.setCancelled(true);
        }
    }

    /** Asks the player to paste a link (or song name) in chat to play it. */
    public void promptLink(Player player) {
        prompt(player, Messages.LINK_PROMPT, text -> plugin.controller().play(player, text, false));
    }

    /** Shows {@code message} and gives the player's next chat message to {@code onText} (main thread). */
    public void prompt(Player player, Component message, Consumer<String> onText) {
        prompts.put(player.getUniqueId(), onText);
        player.sendMessage(message);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        Consumer<String> onText = prompts.remove(player.getUniqueId());
        if (onText == null) {
            return;
        }
        event.setCancelled(true);

        String text = PlainTextComponentSerializer.plainText().serialize(event.message()).trim();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (text.isEmpty() || text.equalsIgnoreCase("cancel")) {
                player.sendMessage(Messages.PROMPT_CANCELLED);
                return;
            }
            onText.accept(text);
        });
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        plugin.playlists().updateOwnerName(event.getPlayer().getUniqueId(), event.getPlayer().getName());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        prompts.remove(event.getPlayer().getUniqueId());
    }
}
