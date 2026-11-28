package me.sbpro.cybervoicechatmusic.commands.music;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import me.sbpro.cybervoicechatmusic.CyberVoiceChatMusic;
import me.sbpro.cybervoicechatmusic.Messages;
import me.sbpro.cybervoicechatmusic.events.EventService;
import me.sbpro.cybervoicechatmusic.events.VoiceEvent;
import me.sbpro.cybervoicechatmusic.menu.EventsMenu;

/** /music event ... (args[0] is "event"). */
final class EventSubcommand {

    private static final List<String> ACTIONS = List.of("list", "join", "leave", "create", "end", "host", "unhost", "playlist");

    private final CyberVoiceChatMusic plugin;

    EventSubcommand(CyberVoiceChatMusic plugin) {
        this.plugin = plugin;
    }

    void execute(Player player, String[] args) {
        EventService service = plugin.eventService();

        // /music event
        if (args.length < 2) {
            if (!service.canJoin(player)) {
                player.sendMessage(Messages.NO_PERMISSION);
                return;
            }
            new EventsMenu(plugin).open(player);
            return;
        }

        switch (args[1].toLowerCase(Locale.ROOT)) {
            // /music event list
            case "list" -> player.sendMessage(Messages.eventList(plugin.events().all()));
            // /music event join <name>
            case "join" -> {
                if (args.length < 3) {
                    player.sendMessage(Messages.usage("/music event join <event>"));
                    return;
                }
                VoiceEvent event = service.require(player, args[2]);
                if (event != null) service.join(player, event);
            }
            // /music event leave
            case "leave" -> service.leave(player);
            // /music event create <name> [password]
            case "create", "start" -> {
                if (args.length < 3) {
                    player.sendMessage(Messages.usage("/music event create <name> [password]"));
                    return;
                }
                service.create(player, args[2], args.length > 3 ? args[3] : null);
            }
            // /music event end [name]
            case "end", "stop" -> {
                VoiceEvent event = args.length > 2 ? service.require(player, args[2]) : current(player);
                if (event != null) service.end(player, event);
            }
            // /music event host <player> [event]
            // /music event unhost <player> [event]
            case "host", "unhost" -> {
                boolean host = args[1].equalsIgnoreCase("host");
                if (args.length < 3) {
                    player.sendMessage(Messages.usage("/music event " + (host ? "host" : "unhost") + " <player> [event]"));
                    return;
                }
                VoiceEvent event = args.length > 3 ? service.require(player, args[3]) : current(player);
                if (event != null) service.setHost(player, event, args[2], host);
            }
            // /music event playlist <event> <playlist|none> [shuffle]
            case "playlist" -> {
                if (args.length < 4) {
                    player.sendMessage(Messages.usage("/music event playlist <event> <playlist|none> [shuffle]"));
                    return;
                }
                VoiceEvent event = service.require(player, args[2]);
                if (event == null) return;
                boolean none = args[3].equalsIgnoreCase("none") || args[3].equalsIgnoreCase("off");
                boolean shuffle = args.length > 4 && args[4].equalsIgnoreCase("shuffle");
                service.setPlaylist(player, event, none ? null : args[3], shuffle);
            }
            default -> player.sendMessage(Messages.EVENT_USAGE);
        }
    }

    /** The event the player is in, telling them if they aren't in one. */
    private VoiceEvent current(Player player) {
        VoiceEvent event = plugin.eventService().current(player);
        if (event == null) player.sendMessage(Messages.NOT_IN_EVENT_NAME_IT);
        return event;
    }

    List<String> tabComplete(CommandSender sender, String[] args) {
        if (args.length == 2) return ACTIONS;
        String action = args[1].toLowerCase(Locale.ROOT);
        if (args.length == 3 && List.of("join", "end", "playlist").contains(action)) return eventNames();
        if (args.length == 4 && action.equals("playlist")) {
            List<String> names = new ArrayList<>(List.of("none"));
            for (var playlist : plugin.playlists().all()) names.add(playlist.name());
            return names;
        }
        if (args.length == 5 && action.equals("playlist")) return List.of("shuffle");
        if (args.length == 3 && List.of("host", "unhost").contains(action)) {
            List<String> names = new ArrayList<>();
            for (Player online : Bukkit.getOnlinePlayers()) names.add(online.getName());
            return names;
        }
        if (args.length == 4 && List.of("host", "unhost").contains(action)) return eventNames();
        return List.of();
    }

    private List<String> eventNames() {
        List<String> names = new ArrayList<>();
        for (VoiceEvent event : plugin.events().all()) names.add(event.name());
        return names;
    }
}
