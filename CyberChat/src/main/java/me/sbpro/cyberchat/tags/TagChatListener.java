package me.sbpro.cyberchat.tags;

import io.papermc.paper.chat.ChatRenderer;
import io.papermc.paper.event.player.AsyncChatEvent;
import me.sbpro.cyberchat.CyberChat;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextReplacementConfig;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

/**
 * Fills in {TAG} in the EssentialsX Chat format, e.g. '&amp;r{DISPLAYNAME}{TAG} &amp;f»&amp;r {MESSAGE}'.
 *
 * EssentialsX leaves {TAG} as plain text in the line it builds and sets its renderer at HIGHEST.
 * CyberChat soft-depends on it, so this HIGHEST listener runs after it, wraps that renderer and
 * swaps the first {TAG} (the format's, which comes before the message) for the player's tag.
 * With no tag equipped it becomes nothing at all.
 */
public class TagChatListener implements Listener {

    public static final String PLACEHOLDER = "{TAG}";

    private final CyberChat plugin;
    private final TagManager manager;

    public TagChatListener(CyberChat plugin, TagManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        Component tag = manager.chatTag(event.getPlayer());
        Component replacement = tag.equals(Component.empty())
                ? Component.empty()
                : Component.text()
                        .append(Component.text(plugin.getConfig().getString("tags.before", " ")))
                        .append(tag)
                        .append(Component.text(plugin.getConfig().getString("tags.after", "")))
                        .build();

        TextReplacementConfig config = TextReplacementConfig.builder()
                .matchLiteral(PLACEHOLDER)
                .once()
                .replacement(replacement)
                .build();

        ChatRenderer original = event.renderer();
        event.renderer((source, displayName, message, viewer) ->
                original.render(source, displayName, message, viewer).replaceText(config));
    }
}
