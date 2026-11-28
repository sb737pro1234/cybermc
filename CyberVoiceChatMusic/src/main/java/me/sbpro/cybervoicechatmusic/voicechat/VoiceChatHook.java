package me.sbpro.cybervoicechatmusic.voicechat;

import java.util.logging.Logger;

import de.maxhenkel.voicechat.api.VoicechatApi;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.VolumeCategory;
import de.maxhenkel.voicechat.api.events.CreateGroupEvent;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.events.RemoveGroupEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStartedEvent;

/** Simple Voice Chat plugin hook: gives us the server API and the "Music" volume slider. */
public class VoiceChatHook implements VoicechatPlugin {

    /** Same id as SimpleVoiceChatMusic, so players keep their music volume slider. */
    public static final String MUSIC_CATEGORY = "streamed_music";

    private final Logger logger;
    private volatile VoicechatServerApi serverApi;
    private volatile boolean registered;
    private volatile GroupRules rules;
    private volatile Runnable onReady;

    public VoiceChatHook(Logger logger) {
        this.logger = logger;
    }

    @Override
    public String getPluginId() {
        return "cybervoicechatmusic";
    }

    @Override
    public void initialize(VoicechatApi api) {
        registered = true;
        // After a reload the voice chat server is already running, so the started event won't fire again
        if (api instanceof VoicechatServerApi server) {
            setup(server);
        }
        logger.info("Connected to Simple Voice Chat.");
    }

    /** Runs (on a voice chat thread) once the voice chat server is ready. Set before registering. */
    public void onReady(Runnable onReady) {
        this.onReady = onReady;
    }

    /** Group rules (create/speak permissions, events). Set before registering with voice chat. */
    public void rules(GroupRules rules) {
        this.rules = rules;
    }

    @Override
    public void registerEvents(EventRegistration registration) {
        registration.registerEvent(VoicechatServerStartedEvent.class, event -> setup(event.getVoicechat()));
        registration.registerEvent(CreateGroupEvent.class, event -> {
            if (rules != null) rules.onCreateGroup(event);
        });
        registration.registerEvent(MicrophonePacketEvent.class, event -> {
            if (rules != null) rules.onMicrophone(event);
        });
        registration.registerEvent(RemoveGroupEvent.class, event -> {
            if (rules != null) rules.onRemoveGroup(event);
        });
    }

    private synchronized void setup(VoicechatServerApi server) {
        if (serverApi == server) {
            return;
        }
        serverApi = server;
        VolumeCategory category = server.volumeCategoryBuilder()
                .setId(MUSIC_CATEGORY)
                .setName("Music")
                .setDescription("The volume of music played with /music.")
                .build();
        server.registerVolumeCategory(category);
        if (onReady != null) onReady.run();
    }

    /** Null until the voice chat server has started. */
    public VoicechatServerApi serverApi() {
        return serverApi;
    }

    public boolean registered() {
        return registered;
    }
}
