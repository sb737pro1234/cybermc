package me.sbpro.cyberannouncements.command;

import me.sbpro.cyberannouncements.Messages;
import me.sbpro.cyberannouncements.manager.ChatLockManager;
import me.sbpro.cyberannouncements.util.UrlUtils;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * /livestream and /content: a media rank announces a link with a title, a clickable chat
 * broadcast and a 5 second chat lock. The two commands only differ in their wording.
 */
public final class MediaCommand implements CommandExecutor {

    /** Wording of one media command. */
    public record Kind(String commandName, String titleAction, String heading, String hoverText) {
        public static final Kind LIVESTREAM = new Kind("livestream", "IS STREAMING", "NEW LIVESTREAM:", "Click to open stream");
        public static final Kind CONTENT = new Kind("content", "HAS UPLOADED", "NEW CONTENT:", "Click to open content");
    }

    private final ChatLockManager chatLockManager;
    private final Kind kind;

    public MediaCommand(ChatLockManager chatLockManager, Kind kind) {
        this.chatLockManager = chatLockManager;
        this.kind = kind;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Messages.PLAYER_ONLY);
            return true;
        }
        if (!player.hasPermission("cyber.media.announce")) {
            player.sendMessage(Messages.NO_PERMISSION);
            return true;
        }
        if (args.length == 0) {
            player.sendMessage(Messages.usageUrl(kind.commandName()));
            return true;
        }

        String url = UrlUtils.normalizeUrl(args[0]);
        if (url == null) {
            player.sendMessage(Messages.INVALID_URL);
            return true;
        }
        String displayUrl = UrlUtils.stripScheme(url);

        Title title = Title.title(
                Messages.mediaTitle(player.getName(), kind.titleAction()),
                Messages.mediaSubtitle(displayUrl)
        );
        Bukkit.getOnlinePlayers().forEach(onlinePlayer -> onlinePlayer.showTitle(title));

        // Chat shows the link without its scheme but opens the full URL.
        Bukkit.broadcast(Messages.mediaBroadcast(kind.heading(), player.getName(), displayUrl, url, kind.hoverText()));

        chatLockManager.lockChat();
        return true;
    }
}
