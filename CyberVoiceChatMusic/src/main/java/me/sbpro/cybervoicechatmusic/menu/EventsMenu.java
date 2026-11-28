package me.sbpro.cybervoicechatmusic.menu;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;


import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

import me.sbpro.cybervoicechatmusic.CyberVoiceChatMusic;
import me.sbpro.cybervoicechatmusic.Messages;
import me.sbpro.cybervoicechatmusic.events.EventService;
import me.sbpro.cybervoicechatmusic.events.VoiceEvent;
import me.sbpro.cybervoicechatmusic.util.AnvilInput;

/** 54-slot list of running events: click to join; managers can start and end events. */
public class EventsMenu extends MusicMenu {

    private static final int SLOTS = 45;
    private static final int BACK = 45, INFO = 49, CREATE = 53;

    private final Map<Integer, VoiceEvent> shown = new HashMap<>();

    public EventsMenu(CyberVoiceChatMusic plugin) {
        super(plugin, 54, Messages.EVENTS_TITLE);
    }

    @Override
    public boolean liveRefresh() {
        return true;
    }

    @Override
    public void render(Player viewer) {
        EventService service = plugin.eventService();
        List<VoiceEvent> events = plugin.events().all();
        VoiceEvent current = service.current(viewer);
        boolean manager = service.canManage(viewer);

        inventory.clear();
        shown.clear();
        for (int i = 0; i < Math.min(SLOTS, events.size()); i++) {
            VoiceEvent event = events.get(i);
            shown.put(i, event);
            boolean here = event == current;
            inventory.setItem(i, item(here ? Material.JUKEBOX : Material.NOTE_BLOCK, Messages.eventItemName(event),
                    Messages.eventItemLore(event, hostNames(event), plugin.events().members(event.groupId()), here, manager,
                            plugin.events().canHost(viewer, event))));
        }

        for (int slot = SLOTS; slot < 54; slot++) {
            inventory.setItem(slot, item(Material.GRAY_STAINED_GLASS_PANE, Messages.FILLER_NAME, List.of()));
        }
        inventory.setItem(BACK, item(Material.ARROW, Messages.BACK_NAME, List.of()));
        inventory.setItem(INFO, item(Material.BELL, Messages.eventsInfoName(events.size()), Messages.EVENTS_INFO_LORE));
        if (manager) {
            inventory.setItem(CREATE, item(Material.LIME_DYE, Messages.CREATE_EVENT_NAME, Messages.CREATE_EVENT_LORE));
        }
    }

    @Override
    public void click(Player player, int slot, ClickType click) {
        EventService service = plugin.eventService();
        VoiceEvent event = shown.get(slot);
        if (event != null) {
            player.playSound(Messages.SOUND_CLICK);
            if (click == ClickType.SHIFT_RIGHT && service.canManage(player)) {
                service.end(player, event);
            } else if (click == ClickType.SHIFT_LEFT && plugin.events().canHost(player, event)) {
                later(() -> new EventPlaylistMenu(plugin, event).open(player));
                return;
            } else if (service.current(player) == event) {
                service.leave(player);
            } else {
                service.join(player, event);
            }
            render(player);
            return;
        }

        switch (slot) {
            case BACK -> later(() -> new MainMenu(plugin).open(player));
            case CREATE -> {
                if (!service.canManage(player)) return;
                later(() -> AnvilInput.open(plugin, player, Messages.ANVIL_EVENT_NAME, Material.NOTE_BLOCK, "",
                        name -> {
                            service.create(player, name.trim(), null);
                            new EventsMenu(plugin).open(player);
                        },
                        () -> new EventsMenu(plugin).open(player)));
            }
            default -> {
                return;
            }
        }
        player.playSound(Messages.SOUND_CLICK);
    }

    private static String hostNames(VoiceEvent event) {
        StringBuilder names = new StringBuilder();
        for (UUID host : event.hosts()) {
            String name = Bukkit.getOfflinePlayer(host).getName();
            if (name == null) continue;
            if (!names.isEmpty()) names.append(", ");
            names.append(name);
        }
        return names.isEmpty() ? event.createdBy() : names.toString();
    }

}
