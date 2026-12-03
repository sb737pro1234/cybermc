package me.sbpro.cybersurvival.tab;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;

import io.papermc.paper.adventure.PaperAdventure;
import net.kyori.adventure.text.Component;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Action;
import net.minecraft.world.level.GameType;

import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Player;

/**
 * The only class that touches Minecraft server internals (NMS), like TAB does: fake tab list entries for the
 * layout, and showing spectators as survival. Written against Paper 26.2, updated for 26.3; check it on every Minecraft update.
 */
final class TabPackets {

    /** TAB's default layout skin (mineskin 7b345c3ca02a429ca9c5061ef70699d3), used for empty slots. */
    static final Skin EMPTY_SKIN = new Skin("ewogICJ0aW1lc3RhbXAiIDogMTYyMzU1MzM3NjQwNCwKICAicHJvZmlsZUlkIiA6ICJmMTA0NzMxZjljYTU0NmI0OTkzNjM4NTlkZWY5N2NjNiIsCiAgInByb2ZpbGVOYW1lIiA6ICJ6aWFkODciLAogICJzaWduYXR1cmVSZXF1aXJlZCIgOiB0cnVlLAogICJ0ZXh0dXJlcyIgOiB7CiAgICAiU0tJTiIgOiB7CiAgICAgICJ1cmwiIDogImh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvOWYzZGVkYTVmOTU1ZDQyNjUwNTMzNjRkMDFkMDk3Y2QyZDkyOGYzNzNlNGU3NzQxMWU2NTZiZTIxMWJjNzE3NSIKICAgIH0KICB9Cn0=", "BYCkmCHr6XxniCyuwn14TFysmliH4ZzJbGe6HgZVJ9xP976QOy1qPJmUiPkOlYaIJymOsIj7/StY7Nhm8Au3OOB11NAzgjqQUs+mzDlMPTlX8ua4os6adAf4EcJ1NL3tzLMVXZ7O6tyr2Lhq3BVSVazRcblrb91wxWb1Sl/0AyMmd0FApiCfXLoDs0YttuwpVIV+We3eaxSLENNfjOVwNIx6MBLgDROX6zpUZRjN2v9mov/ymbUAu04IQJFki4BfZhud4PUjoncLPx7BaNmVhtdx6/aOTjuu2BfbZf9FIhM++0Rke6nSOUi6TEvdfVfuFb3v3DkxnQ3blfkT0GlH6P1F4lFxl2c6BS9hs3/7Ovs+DArEE6NzvrDZqvfTt6tUg6/ZjBdFQ5kPF1zd3hnzMfo3ouGGI5PhKvl5YInHynol1Jk/d1YauOjxjIhKCcYrZ91P75O7uf2dKzRxgQiq0IkGPXF0yDzE2GXNpWhlKx0NrDxlWeh3C3vQvDxUPh/dMNke1vjis01YUl5uo1pKg+tjoJawNjaANGjjrVRbJ1cs/fllnJuKnxCFrzRcS2flNM+miczX3ILBNxATfCKwiKHE08DzMxZZvDIYh4O1JswyaS7+P/gxWLdwed23eHT67A+mh+s0LrPjmOIj1PRV9a2zA+O8N9K+kmxxV/5oVTE=");

    /** A skin texture (value + Mojang signature). */
    record Skin(String value, String signature) {}

    /** One fake tab entry. */
    record Entry(UUID id, Skin skin, Component name, int ping, int order) {}

    private TabPackets() {}

    /** Adds fake entries (listed, survival, hat layer on). */
    static void add(Player viewer, List<Entry> entries) {
        if (entries.isEmpty()) return;
        List<ClientboundPlayerInfoUpdatePacket.Entry> nms = new ArrayList<>(entries.size());
        for (Entry entry : entries) nms.add(toNms(entry));
        send(viewer, new ClientboundPlayerInfoUpdatePacket(EnumSet.of(
                Action.ADD_PLAYER, Action.UPDATE_LISTED, Action.UPDATE_LATENCY, Action.UPDATE_DISPLAY_NAME,
                Action.UPDATE_GAME_MODE, Action.UPDATE_LIST_ORDER, Action.UPDATE_HAT), nms));
    }

    /** Updates the name and ping of entries that are already added. */
    static void update(Player viewer, List<Entry> entries) {
        if (entries.isEmpty()) return;
        List<ClientboundPlayerInfoUpdatePacket.Entry> nms = new ArrayList<>(entries.size());
        for (Entry entry : entries) nms.add(toNms(entry));
        send(viewer, new ClientboundPlayerInfoUpdatePacket(
                EnumSet.of(Action.UPDATE_DISPLAY_NAME, Action.UPDATE_LATENCY), nms));
    }

    static void remove(Player viewer, List<UUID> ids) {
        if (ids.isEmpty()) return;
        send(viewer, new ClientboundPlayerInfoRemovePacket(ids));
    }

    /** Tells the viewer that {@code target} is in survival (only the tab list look, nothing else changes). */
    static void showAsSurvival(Player viewer, Player target) {
        ClientboundPlayerInfoUpdatePacket.Entry entry = new ClientboundPlayerInfoUpdatePacket.Entry(
                target.getUniqueId(), null, false, 0, GameType.SURVIVAL, null, true, 0, null);
        send(viewer, new ClientboundPlayerInfoUpdatePacket(EnumSet.of(Action.UPDATE_GAME_MODE), entry));
    }

    private static ClientboundPlayerInfoUpdatePacket.Entry toNms(Entry entry) {
        Multimap<String, Property> properties = LinkedHashMultimap.create();
        if (entry.skin() != null) {
            properties.put("textures", new Property("textures", entry.skin().value(), entry.skin().signature()));
        }
        GameProfile profile = new GameProfile(entry.id(), "", new PropertyMap(properties));
        return new ClientboundPlayerInfoUpdatePacket.Entry(entry.id(), profile, true, entry.ping(), GameType.SURVIVAL,
                PaperAdventure.asVanilla(entry.name()), true, entry.order(), null);
    }

    private static void send(Player viewer, net.minecraft.network.protocol.Packet<?> packet) {
        ((CraftPlayer) viewer).getHandle().connection.send(packet);
    }
}
