package me.sbpro.cybervoicechatmusic.voicechat;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import de.maxhenkel.voicechat.api.Group;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.events.CreateGroupEvent;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.events.RemoveGroupEvent;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import me.sbpro.cybervoicechatmusic.CyberVoiceChatMusic;
import me.sbpro.cybervoicechatmusic.Messages;
import me.sbpro.cybervoicechatmusic.Permissions;
import me.sbpro.cybervoicechatmusic.events.VoiceEvent;

/**
 * Voice chat group rules: who may create groups and who may talk inside groups. Proximity chat is never touched.
 *
 * <p>Voice chat events run on its own threads, many times a second, so permissions are copied into sets once a
 * second on the main thread ({@link #refresh()}) instead of being checked per packet.</p>
 */
public final class GroupRules {

    private static final long NOTICE_COOLDOWN_MS = 4000;

    private final CyberVoiceChatMusic plugin;

    private final Set<UUID> mayCreate = ConcurrentHashMap.newKeySet();
    private final Set<UUID> maySpeakInGroups = ConcurrentHashMap.newKeySet();
    private final Set<UUID> eventManagers = ConcurrentHashMap.newKeySet();
    /** Last "you're muted" notice per player. */
    private final Map<UUID, Long> lastNotice = new ConcurrentHashMap<>();

    public GroupRules(CyberVoiceChatMusic plugin) {
        this.plugin = plugin;
    }

    /** Copies permissions for the voice chat threads. Main thread, every second. */
    public void refresh() {
        Set<UUID> online = ConcurrentHashMap.newKeySet();
        for (Player player : Bukkit.getOnlinePlayers()) {
            UUID uuid = player.getUniqueId();
            online.add(uuid);
            update(mayCreate, uuid, player.hasPermission(Permissions.GROUP_CREATE));
            update(maySpeakInGroups, uuid, player.hasPermission(Permissions.GROUP_SPEAK));
            update(eventManagers, uuid, player.hasPermission(Permissions.EVENT_MANAGE));
        }
        mayCreate.retainAll(online);
        maySpeakInGroups.retainAll(online);
        eventManagers.retainAll(online);
        lastNotice.keySet().retainAll(online);
    }

    private static void update(Set<UUID> set, UUID uuid, boolean allowed) {
        if (allowed) set.add(uuid);
        else set.remove(uuid);
    }

    // ---------------------------------------------------------------
    // Voice chat events (voice chat threads)
    // ---------------------------------------------------------------

    void onCreateGroup(CreateGroupEvent event) {
        VoicechatConnection connection = event.getConnection();
        // No connection = created by a plugin (our events), always allowed
        if (connection == null || !plugin.settings().groupsRequireCreatePermission()) return;
        UUID uuid = connection.getPlayer().getUuid();
        if (mayCreate.contains(uuid)) return;

        event.cancel();
        tell(uuid, Messages.GROUP_CREATE_DENIED);
    }

    void onMicrophone(MicrophonePacketEvent event) {
        VoicechatConnection sender = event.getSenderConnection();
        if (sender == null) return;
        Group group = sender.getGroup();
        // Not in a group = proximity chat, never muted here
        if (group == null) return;
        UUID uuid = sender.getPlayer().getUuid();

        VoiceEvent voiceEvent = plugin.events().get(group.getId());
        if (voiceEvent != null) {
            if (voiceEvent.isHost(uuid) || eventManagers.contains(uuid)) return;
            event.cancel();
            notice(uuid, Messages.EVENT_MUTED_ACTION_BAR);
            return;
        }

        if (!plugin.settings().groupsRequireSpeakPermission() || maySpeakInGroups.contains(uuid)) return;
        event.cancel();
        notice(uuid, Messages.GROUP_MUTED_ACTION_BAR);
    }

    void onRemoveGroup(RemoveGroupEvent event) {
        if (event.getGroup() == null) return;
        UUID groupId = event.getGroup().getId();
        plugin.events().forget(groupId);
        // Music kept paused for an empty group must go once the group itself is gone
        var music = plugin.musicManager().find(groupId);
        if (music != null) music.destroy();
    }

    // ---------------------------------------------------------------
    // Messages (hop to the main thread)
    // ---------------------------------------------------------------

    private void notice(UUID uuid, net.kyori.adventure.text.Component actionBar) {
        long now = System.currentTimeMillis();
        Long last = lastNotice.get(uuid);
        if (last != null && now - last < NOTICE_COOLDOWN_MS) return;
        lastNotice.put(uuid, now);
        if (!plugin.isEnabled()) return;
        Bukkit.getScheduler().runTask(plugin, () -> {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) player.sendActionBar(actionBar);
        });
    }

    private void tell(UUID uuid, net.kyori.adventure.text.Component message) {
        if (!plugin.isEnabled()) return;
        Bukkit.getScheduler().runTask(plugin, () -> {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) player.sendMessage(message);
        });
    }
}
