package me.sbpro.cybervoicechatmusic;

import de.maxhenkel.voicechat.api.BukkitVoicechatService;

import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import me.sbpro.cybervoicechatmusic.audio.MusicManager;
import me.sbpro.cybervoicechatmusic.commands.music.MusicCommand;
import me.sbpro.cybervoicechatmusic.events.EventManager;
import me.sbpro.cybervoicechatmusic.events.EventService;
import me.sbpro.cybervoicechatmusic.menu.MenuListener;
import me.sbpro.cybervoicechatmusic.menu.MusicMenu;
import me.sbpro.cybervoicechatmusic.music.MusicController;
import me.sbpro.cybervoicechatmusic.playlist.PlaylistManager;
import me.sbpro.cybervoicechatmusic.playlist.PlaylistService;
import me.sbpro.cybervoicechatmusic.spotify.SpotifyClient;
import me.sbpro.cybervoicechatmusic.voicechat.GroupRules;
import me.sbpro.cybervoicechatmusic.voicechat.VoiceChatHook;

public final class CyberVoiceChatMusic extends JavaPlugin {

    private Settings settings;
    private VoiceChatHook voiceChat;
    private MusicManager musicManager;
    private SpotifyClient spotify;
    private MusicController controller;
    private MenuListener menuListener;
    private PlaylistManager playlists;
    private PlaylistService playlistService;
    private EventManager events;
    private GroupRules groupRules;
    private EventService eventService;

    @Override
    public void onEnable() {

        // Config
        settings = new Settings(this);
        settings.load();

        // Voice chat
        events = new EventManager(this);
        groupRules = new GroupRules(this);
        eventService = new EventService(this);
        voiceChat = new VoiceChatHook(getLogger());
        voiceChat.rules(groupRules);
        // Saved events come back once voice chat is running (their groups have to be created again)
        voiceChat.onReady(() -> {
            if (isEnabled()) getServer().getScheduler().runTask(this, () -> events.restore());
        });
        BukkitVoicechatService service = getServer().getServicesManager().load(BukkitVoicechatService.class);
        if (service != null) {
            service.registerPlugin(voiceChat);
        } else {
            getLogger().warning("Simple Voice Chat's service wasn't found. Use /music reregister once it has loaded.");
        }

        // Music
        musicManager = new MusicManager(this);
        spotify = new SpotifyClient(settings, getLogger());
        controller = new MusicController(this);

        // Playlists
        playlists = new PlaylistManager(this);
        playlists.load();
        playlistService = new PlaylistService(this);
        if (!settings.hasSpotifyCredentials()) {
            getLogger().info("Spotify: no API keys set - links still work, searching Spotify by name is disabled.");
        }

        // Commands
        MusicCommand musicCommand = new MusicCommand(this);
        getCommand("music").setExecutor(musicCommand);
        getCommand("music").setTabCompleter(musicCommand);

        // Listeners
        menuListener = new MenuListener(this);
        getServer().getPluginManager().registerEvents(menuListener, this);

        // Live menus (progress bars) and saving the YouTube sign-in
        getServer().getScheduler().runTaskTimer(this, this::refreshMenus, 20L, 20L);
        // Voice chat group permissions (copied for the voice chat threads)
        groupRules.refresh();
        getServer().getScheduler().runTaskTimer(this, groupRules::refresh, 20L, 20L);
        // Playlist events: start their music when someone is there
        getServer().getScheduler().runTaskTimer(this, () -> events.tick(), 40L, 40L);
        getServer().getScheduler().runTaskTimerAsynchronously(this, () -> musicManager.persistOauthToken(), 200L, 200L);
    }

    @Override
    public void onDisable() {
        // Close open menus so nothing can be clicked while the plugin is gone
        for (Player player : getServer().getOnlinePlayers()) {
            if (player.getOpenInventory().getTopInventory().getHolder(false) instanceof MusicMenu) {
                player.closeInventory();
            }
        }

        // Remove the events' voice chat groups (events.yml is kept, they come back on the next start)
        if (events != null) {
            events.shutdown();
        }
        if (musicManager != null) {
            musicManager.persistOauthToken();
            musicManager.shutdown();
        }
        if (voiceChat != null) {
            getServer().getServicesManager().unregister(voiceChat);
        }
    }

    /** Logs only when debug: true is set in config.yml. */
    public void debug(String message) {
        if (settings != null && settings.debug()) getLogger().info("[debug] " + message);
    }

    private void refreshMenus() {
        for (Player player : getServer().getOnlinePlayers()) {
            if (player.getOpenInventory().getTopInventory().getHolder(false) instanceof MusicMenu menu && menu.liveRefresh()) {
                menu.render(player);
            }
        }
    }

    public Settings settings() {
        return settings;
    }

    public VoiceChatHook voiceChat() {
        return voiceChat;
    }

    public MusicManager musicManager() {
        return musicManager;
    }

    public SpotifyClient spotify() {
        return spotify;
    }

    public MusicController controller() {
        return controller;
    }

    public PlaylistManager playlists() {
        return playlists;
    }

    public PlaylistService playlistService() {
        return playlistService;
    }

    public EventManager events() {
        return events;
    }

    public EventService eventService() {
        return eventService;
    }

    public MenuListener menuListener() {
        return menuListener;
    }
}
