package me.sbpro.cyberchat.chatcolor;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

public class ChatColorListener implements Listener {

    private final ChatColorManager manager;

    public ChatColorListener(
            ChatColorManager manager
    ) {
        this.manager = manager;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onChat(
            AsyncChatEvent event
    ) {

        Player player =
                event.getPlayer();

        PlayerChatColor color =
                manager.getColor(
                        player.getUniqueId()
                );

        TextColor textColor =
                color.getColor();

        /*
         * A custom hex colour overrides the preset,
         * as long as they still have the permission.
         */
        TextColor custom =
                manager.getCustomColor(
                        player.getUniqueId()
                );

        if (custom != null
                && player.hasPermission(
                        ChatColorMenu.CUSTOM_PERMISSION
                )) {

            textColor = custom;
        }

        boolean bold =
                manager.isBold(
                        player.getUniqueId()
                );

        event.message(
                event.message()
                        .color(
                                textColor
                        )
                        .decoration(
                                TextDecoration.BOLD,
                                bold
                        )
        );
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        ChatColorMenu.forget(event.getPlayer().getUniqueId());
    }
}
