package me.sbpro.cyberchat.chatcolor;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.UUID;

/** Colours (and optionally bolds) every chat message with the sender's chosen colour. */
public class ChatColorListener implements Listener {

    private final ChatColorManager manager;

    public ChatColorListener(ChatColorManager manager) {
        this.manager = manager;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();

        // A custom hex colour overrides the preset, as long as they still have the permission.
        TextColor textColor = manager.getColor(uuid).getColor();
        TextColor custom = manager.getCustomColor(uuid);
        if (custom != null && player.hasPermission(ChatColorMenu.CUSTOM_PERMISSION)) {
            textColor = custom;
        }

        event.message(event.message()
                .color(textColor)
                .decoration(TextDecoration.BOLD, manager.isBold(uuid)));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        ChatColorMenu.forget(event.getPlayer().getUniqueId());
    }
}
