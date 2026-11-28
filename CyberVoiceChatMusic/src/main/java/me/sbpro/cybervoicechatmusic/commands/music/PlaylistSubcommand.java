package me.sbpro.cybervoicechatmusic.commands.music;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import me.sbpro.cybervoicechatmusic.CyberVoiceChatMusic;
import me.sbpro.cybervoicechatmusic.Messages;
import me.sbpro.cybervoicechatmusic.Permissions;
import me.sbpro.cybervoicechatmusic.menu.PlaylistMenu;
import me.sbpro.cybervoicechatmusic.menu.PlaylistsMenu;
import me.sbpro.cybervoicechatmusic.playlist.Playlist;
import me.sbpro.cybervoicechatmusic.playlist.PlaylistService;

/** /music playlist ... (args[0] is "playlist"). */
final class PlaylistSubcommand {

    private static final List<String> ACTIONS = List.of("list", "view", "play", "shuffle", "create", "delete",
            "rename", "add", "remove", "clear");
    /** Actions whose second argument is an existing playlist name. */
    private static final List<String> NAMED = List.of("view", "play", "shuffle", "delete", "rename", "add", "remove", "clear");

    private final CyberVoiceChatMusic plugin;

    PlaylistSubcommand(CyberVoiceChatMusic plugin) {
        this.plugin = plugin;
    }

    void execute(Player player, String[] args) {
        if (!plugin.controller().check(player, Permissions.PLAYLIST)) return;
        PlaylistService service = plugin.playlistService();

        // /music playlist
        if (args.length < 2) {
            new PlaylistsMenu(plugin, 0).open(player);
            return;
        }

        String action = args[1].toLowerCase(Locale.ROOT);
        switch (action) {
            // /music playlist list
            case "list" -> player.sendMessage(Messages.playlistList(plugin.playlists().all()));
            // /music playlist create <name>
            case "create", "new" -> {
                if (args.length < 3) {
                    player.sendMessage(Messages.usage("/music playlist create <name>"));
                    return;
                }
                Playlist created = service.create(player, args[2]);
                if (created != null) new PlaylistMenu(plugin, created, 0).open(player);
            }
            default -> {
                if (!NAMED.contains(action)) {
                    player.sendMessage(Messages.PLAYLIST_USAGE);
                    return;
                }
                if (args.length < 3) {
                    player.sendMessage(Messages.usage("/music playlist " + action + " <playlist>"
                            + switch (action) {
                                case "rename" -> " <new name>";
                                case "add" -> " [song|link]";
                                case "remove" -> " <#>";
                                default -> "";
                            }));
                    return;
                }
                Playlist playlist = service.require(player, args[2]);
                if (playlist == null) return;
                String rest = String.join(" ", Arrays.copyOfRange(args, 3, args.length));

                switch (action) {
                    // /music playlist view <name>
                    case "view" -> new PlaylistMenu(plugin, playlist, 0).open(player);
                    // /music playlist play <name>
                    case "play" -> service.play(player, playlist, false);
                    // /music playlist shuffle <name>
                    case "shuffle" -> service.play(player, playlist, true);
                    // /music playlist delete <name>
                    case "delete" -> service.delete(player, playlist);
                    // /music playlist rename <name> <new name>
                    case "rename" -> {
                        if (args.length < 4) {
                            player.sendMessage(Messages.usage("/music playlist rename <playlist> <new name>"));
                            return;
                        }
                        service.rename(player, playlist, args[3]);
                    }
                    // /music playlist add <name> [song|link]
                    case "add" -> service.addQuery(player, playlist, rest);
                    // /music playlist remove <name> <#>
                    case "remove" -> {
                        try {
                            service.removeSong(player, playlist, Integer.parseInt(args.length > 3 ? args[3] : ""));
                        } catch (NumberFormatException e) {
                            player.sendMessage(Messages.usage("/music playlist remove <playlist> <#>"));
                        }
                    }
                    // /music playlist clear <name>
                    case "clear" -> service.clear(player, playlist);
                    default -> player.sendMessage(Messages.PLAYLIST_USAGE);
                }
            }
        }
    }

    List<String> tabComplete(CommandSender sender, String[] args) {
        if (args.length == 2) {
            return ACTIONS;
        }
        if (args.length == 3 && NAMED.contains(args[1].toLowerCase(Locale.ROOT))) {
            List<String> names = new ArrayList<>();
            boolean editAction = !List.of("view", "play", "shuffle").contains(args[1].toLowerCase(Locale.ROOT));
            for (Playlist playlist : plugin.playlists().all()) {
                if (!editAction || !(sender instanceof Player player) || plugin.playlistService().canEdit(player, playlist)) {
                    names.add(playlist.name());
                }
            }
            return names;
        }
        return List.of();
    }
}
