package me.sbpro.cybervoicechatmusic.commands.music;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import de.maxhenkel.voicechat.api.BukkitVoicechatService;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import me.sbpro.cybervoicechatmusic.CyberVoiceChatMusic;
import me.sbpro.cybervoicechatmusic.Messages;
import me.sbpro.cybervoicechatmusic.Permissions;
import me.sbpro.cybervoicechatmusic.audio.LoopMode;
import me.sbpro.cybervoicechatmusic.menu.MainMenu;
import me.sbpro.cybervoicechatmusic.menu.QueueMenu;
import me.sbpro.cybervoicechatmusic.music.MusicController;
import me.sbpro.cybervoicechatmusic.music.MusicController.SearchProvider;
import me.sbpro.cybervoicechatmusic.util.Durations;

public class MusicCommand implements CommandExecutor, TabCompleter {

    private static final String ADMIN_PERMISSION = Permissions.ADMIN;
    private static final List<String> SUBCOMMANDS = List.of("help", "play", "playnext", "search", "spotify", "skip",
            "skipto", "pause", "resume", "stop", "queue", "playing", "volume", "bassboost", "loop", "shuffle", "clear",
            "remove", "seek", "kill", "playlist", "event");
    private static final List<String> ADMIN_SUBCOMMANDS = List.of("reload", "reregister");

    private final CyberVoiceChatMusic plugin;
    private final PlaylistSubcommand playlists;
    private final EventSubcommand events;

    public MusicCommand(CyberVoiceChatMusic plugin) {
        this.plugin = plugin;
        this.playlists = new PlaylistSubcommand(plugin);
        this.events = new EventSubcommand(plugin);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        boolean admin = sender.hasPermission(ADMIN_PERMISSION);

        // /music
        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(Messages.help(admin));
                return true;
            }
            new MainMenu(plugin).open(player);
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        String rest = String.join(" ", Arrays.copyOfRange(args, 1, args.length));

        // Admin commands work from console
        switch (sub) {
            // /music reload
            case "reload" -> {
                if (!admin) {
                    sender.sendMessage(Messages.NO_PERMISSION);
                    return true;
                }
                plugin.settings().load();
                sender.sendMessage(Messages.RELOADED);
                return true;
            }
            // /music reregister
            case "reregister" -> {
                if (!admin) {
                    sender.sendMessage(Messages.NO_PERMISSION);
                    return true;
                }
                reregister(sender);
                return true;
            }
            // /music help
            case "help" -> {
                sender.sendMessage(Messages.help(admin));
                return true;
            }
            default -> {
            }
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage(Messages.PLAYER_ONLY);
            return true;
        }
        MusicController controller = plugin.controller();

        switch (sub) {
            // /music play <song|link>
            case "play", "p" -> controller.play(player, rest, false);
            // /music playnext <song|link>
            case "playnext", "next" -> controller.play(player, rest, true);
            // /music search <song>
            case "search", "find" -> controller.search(player, rest, controller.defaultProvider(player));
            // /music spotify <song>
            case "spotify" -> controller.search(player, rest, SearchProvider.SPOTIFY);
            // /music skip
            case "skip" -> controller.skip(player);
            // /music skipto <#>
            case "skipto" -> {
                Integer position = number(player, args, "/music skipto <queue #>");
                if (position != null) controller.skipTo(player, position);
            }
            // /music pause
            case "pause" -> controller.pause(player, true);
            // /music resume
            case "resume", "unpause" -> controller.pause(player, false);
            // /music stop
            case "stop" -> controller.stop(player);
            // /music queue
            case "queue", "q" -> QueueMenu.show(plugin, player, 0);
            // /music playing
            case "playing", "np", "nowplaying" -> controller.nowPlaying(player);
            // /music volume <0-max>
            case "volume", "vol" -> {
                Integer volume = number(player, args, "/music volume <0-" + plugin.settings().maxVolume() + ">");
                if (volume != null) controller.setVolume(player, volume);
            }
            // /music bassboost <0-200>
            case "bassboost", "bass" -> {
                Integer percent = number(player, args, "/music bassboost <0-200>");
                if (percent != null) controller.setBassBoost(player, percent);
            }
            // /music loop [off|song|queue]
            case "loop", "repeat" -> {
                if (args.length < 2) {
                    controller.cycleLoop(player);
                    return true;
                }
                LoopMode mode = LoopMode.parse(args[1]);
                if (mode == null) {
                    player.sendMessage(Messages.usage("/music loop [off|song|queue]"));
                    return true;
                }
                controller.setLoop(player, mode);
            }
            // /music shuffle
            case "shuffle" -> controller.shuffle(player);
            // /music clear
            case "clear" -> controller.clear(player);
            // /music remove <#>
            case "remove", "rm" -> {
                Integer position = number(player, args, "/music remove <queue #>");
                if (position != null) controller.remove(player, position);
            }
            // /music seek <m:ss>
            case "seek" -> {
                if (args.length < 2) {
                    player.sendMessage(Messages.usage("/music seek <m:ss>"));
                    return true;
                }
                long position = Durations.parse(args[1]);
                if (position < 0) {
                    player.sendMessage(Messages.INVALID_TIME);
                    return true;
                }
                controller.seek(player, position);
            }
            // /music kill
            case "kill" -> controller.kill(player);
            // /music playlist ...
            case "playlist", "playlists", "pl" -> playlists.execute(player, args);
            // /music event ...
            case "event", "events" -> events.execute(player, args);
            default -> player.sendMessage(Messages.help(admin));
        }
        return true;
    }

    /** args[1] as a number, or null after telling the player what's wrong. */
    private static Integer number(Player player, String[] args, String usage) {
        if (args.length < 2) {
            player.sendMessage(Messages.usage(usage));
            return null;
        }
        try {
            return Integer.parseInt(args[1].replace("%", ""));
        } catch (NumberFormatException e) {
            player.sendMessage(Messages.INVALID_NUMBER);
            return null;
        }
    }

    private void reregister(CommandSender sender) {
        if (plugin.voiceChat().registered()) {
            sender.sendMessage(Messages.VOICECHAT_ALREADY_REGISTERED);
            return;
        }
        BukkitVoicechatService service = plugin.getServer().getServicesManager().load(BukkitVoicechatService.class);
        if (service == null) {
            sender.sendMessage(Messages.VOICECHAT_SERVICE_MISSING);
            return;
        }
        service.registerPlugin(plugin.voiceChat());
        sender.sendMessage(Messages.VOICECHAT_REGISTER_ATTEMPTED);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> options;
        if (args.length >= 2 && List.of("event", "events").contains(args[0].toLowerCase(Locale.ROOT))) {
            String typed = args[args.length - 1].toLowerCase(Locale.ROOT);
            return events.tabComplete(sender, args).stream().filter(name -> name.toLowerCase(Locale.ROOT).startsWith(typed)).toList();
        }
        if (args.length >= 2 && List.of("playlist", "playlists", "pl").contains(args[0].toLowerCase(Locale.ROOT))) {
            List<String> names = playlists.tabComplete(sender, args);
            String typed = args[args.length - 1].toLowerCase(Locale.ROOT);
            return names.stream().filter(name -> name.toLowerCase(Locale.ROOT).startsWith(typed)).toList();
        }
        if (args.length == 1) {
            options = new ArrayList<>(SUBCOMMANDS);
            if (sender.hasPermission(ADMIN_PERMISSION)) options.addAll(ADMIN_SUBCOMMANDS);
        } else if (args.length == 2) {
            options = switch (args[0].toLowerCase(Locale.ROOT)) {
                case "play", "playnext", "search" -> List.of("https://open.spotify.com/", "scsearch:", "ytsearch:", "ytmsearch:");
                case "volume", "vol" -> List.of("10", "25", "50", "75", "100");
                case "bassboost", "bass" -> List.of("0", "25", "50", "100", "200");
                case "loop", "repeat" -> List.of("off", "song", "queue");
                case "seek" -> List.of("0:30", "1:00", "2:00");
                default -> List.of();
            };
        } else {
            return List.of();
        }

        String typed = args[args.length - 1].toLowerCase(Locale.ROOT);
        List<String> matches = new ArrayList<>();
        for (String option : options) {
            if (option.toLowerCase(Locale.ROOT).startsWith(typed)) matches.add(option);
        }
        return matches;
    }
}
