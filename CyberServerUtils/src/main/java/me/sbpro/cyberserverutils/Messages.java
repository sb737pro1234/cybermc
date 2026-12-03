package me.sbpro.cyberserverutils;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.title.Title;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;

import me.sbpro.cyberserverutils.clearing.EntityCounts;
import me.sbpro.cyberserverutils.commands.laggychunks.ChunkResult;
import me.sbpro.cyberserverutils.lostitems.LostItem;

public final class Messages {

    private Messages() {}

    public static final TextColor CUSTOM = TextColor.color(0x00AAFF);

    public static final Component PREFIX = prefix("SERVER UTILS");
    public static final Component CLEAR_PREFIX = prefix("CLEARLAG");
    public static final Component CHUNKS_PREFIX = prefix("CHUNKS");

    private static Component prefix(String name) {
        return Component.text()
                .append(Component.text(name, CUSTOM, TextDecoration.BOLD))
                .append(Component.text(" » ", NamedTextColor.DARK_GRAY))
                .build();
    }

    // Standard errors (unprefixed)
    public static final Component PLAYER_ONLY = Component.text(
            "You must be a player to use this command.",
            NamedTextColor.RED
    );

    public static final Component NO_PERMISSION = Component.text(
            "You do not have permission to use this command.",
            NamedTextColor.RED
    );

    private static Component value(Object value) {
        return Component.text(String.valueOf(value), CUSTOM);
    }

    private static Component white(String text) {
        return Component.text(text, NamedTextColor.WHITE);
    }

    /** 1h 2m 3s style, skipping empty hours/minutes. */
    public static String formatTime(int seconds) {
        int hours = seconds / 3600;
        int minutes = (seconds % 3600) / 60;
        int secs = seconds % 60;
        StringBuilder builder = new StringBuilder();
        if (hours > 0) {
            builder.append(hours).append("h ");
        }
        if (minutes > 0) {
            builder.append(minutes).append("m ");
        }
        return builder.append(secs).append("s").toString();
    }

    // ---------------------------------------------------------------
    // /serverutils
    // ---------------------------------------------------------------

    public static final Component CONFIG_RELOADED = PREFIX.append(white("CyberServerUtils config has been reloaded."));

    public static Component usageServerUtils(String label) {
        return Component.text("Usage: /" + label + " reload", NamedTextColor.RED);
    }

    // ---------------------------------------------------------------
    // Entity clearing (action bar)
    // ---------------------------------------------------------------

    public static final Sound SOUND_CLEAR_WARNING = Sound.sound(Key.key("block.note_block.pling"), Sound.Source.MASTER, 1F, 1.2F);

    public static Component clearWarning(int seconds) {
        return CLEAR_PREFIX
                .append(white("Entities will be cleared in "))
                .append(value(seconds))
                .append(white(seconds == 1 ? " second" : " seconds"));
    }

    public static final Component DROP_LOCKED = CLEAR_PREFIX.append(Component.text(
            "You can't drop items right before an entity clear.", NamedTextColor.RED));
    public static final Component FROZEN = CLEAR_PREFIX.append(Component.text(
            "You can't do that while entities are being cleared.", NamedTextColor.RED));

    /** Shown (and resent) every second of the freeze. */
    public static Title freezeTitle(int seconds) {
        return Title.title(
                Component.text("Entity Clear in Progress", CUSTOM, TextDecoration.BOLD),
                white("Do not move - ").append(value(seconds)).append(white(seconds == 1 ? " second" : " seconds")),
                Title.Times.times(Duration.ZERO, Duration.ofMillis(1500), Duration.ofMillis(250))
        );
    }

    public static Component clearComplete(int count) {
        return CLEAR_PREFIX
                .append(white("Cleared "))
                .append(value(count))
                .append(white(count == 1 ? " entity" : " entities"));
    }

    // ---------------------------------------------------------------
    // /clearlag
    // ---------------------------------------------------------------

    public static Component usageClearLag(String label, boolean admin) {
        return Component.text(admin ? "Usage: /" + label + " [now|status|safemobs]" : "Usage: /" + label + " [safemobs]", NamedTextColor.RED);
    }

    public static final Component CLEAR_DISABLED = CLEAR_PREFIX.append(Component.text("Automatic entity clearing is disabled.", NamedTextColor.RED));

    public static Component nextClear(int seconds) {
        return CLEAR_PREFIX
                .append(white("The next entity clear is in "))
                .append(value(formatTime(seconds)))
                .append(white("."));
    }

    public static Component clearStarted(int seconds) {
        return CLEAR_PREFIX
                .append(white("Entity clear started. Entities will be cleared in "))
                .append(value(seconds))
                .append(white(" seconds."));
    }

    public static Component clearAlreadySoon(int seconds) {
        return CLEAR_PREFIX
                .append(Component.text("An entity clear is already happening in ", NamedTextColor.RED))
                .append(value(seconds))
                .append(Component.text(seconds == 1 ? " second." : " seconds.", NamedTextColor.RED));
    }

    public static Component clearedManually(int count, long millis) {
        return CLEAR_PREFIX
                .append(white("Cleared "))
                .append(value(count))
                .append(white(count == 1 ? " entity in " : " entities in "))
                .append(value(millis + "ms"))
                .append(white("."));
    }

    // /clearlag status
    public static final Component STATUS_HEADER = CLEAR_PREFIX.append(white("Entity clear status:"));

    private static Component statusLine(String label, Component value) {
        return Component.text(" • ", NamedTextColor.DARK_GRAY)
                .append(Component.text(label + ": ", NamedTextColor.GRAY))
                .append(value);
    }

    public static Component statusNext(int seconds) {
        return statusLine("Next clear", value(formatTime(seconds)));
    }

    public static Component statusInterval(int interval) {
        return statusLine("Interval", value(formatTime(interval)));
    }

    public static Component statusLock(int dropLock, int freeze) {
        return statusLine("Drop lock / freeze", value(dropLock + "s").append(white(" / ")).append(value(freeze + "s")));
    }

    // ---------------------------------------------------------------
    // /laggychunks
    // ---------------------------------------------------------------

    public static final Component CHUNKS_DISABLED = CHUNKS_PREFIX.append(Component.text("The chunk finder is disabled.", NamedTextColor.RED));

    public static Component usageLaggyChunks(String label) {
        return Component.text("Usage: /" + label, NamedTextColor.RED);
    }

    public static Component noLaggyChunks(int threshold) {
        return CHUNKS_PREFIX
                .append(white("No chunks with "))
                .append(value(threshold))
                .append(white("+ entities in anyone's view distance."));
    }

    // /laggychunks menu
    public static final Component LAGGY_CHUNKS_TITLE = Component.text("Laggy Chunks", CUSTOM);
    public static final Component CHUNKS_MENU_PREVIOUS = item("Previous Page", CUSTOM);
    public static final Component CHUNKS_MENU_NEXT = item("Next Page", CUSTOM);
    public static final Component CHUNKS_MENU_REFRESH = item("Refresh", CUSTOM).decorate(TextDecoration.BOLD);
    public static final List<Component> CHUNKS_MENU_REFRESH_LORE = List.of(item("Scan every player's view distance again.", NamedTextColor.WHITE));
    public static final Component CHUNKS_MENU_INFO_NAME = item("Laggy Chunks", CUSTOM).decorate(TextDecoration.BOLD);

    public static List<Component> laggyChunksInfoLore(int chunks, int threshold, int players, int page, int pages) {
        return List.of(
                loreValue("Chunks found", value(chunks).decoration(TextDecoration.ITALIC, false)),
                loreValue("Threshold", item(threshold + "+ entities", NamedTextColor.WHITE)),
                loreValue("Players scanned", item(String.valueOf(players), NamedTextColor.WHITE)),
                loreValue("Page", item(page + "/" + pages, NamedTextColor.WHITE)),
                Component.empty(),
                item("Every world, every player's view distance.", NamedTextColor.GRAY)
        );
    }

    public static Component laggyChunkName(int rank, int chunkX, int chunkZ) {
        return item("#" + rank + " ", NamedTextColor.GRAY).append(item("Chunk " + chunkX + ", " + chunkZ, CUSTOM).decorate(TextDecoration.BOLD));
    }

    public static List<Component> laggyChunkLore(ChunkResult result) {
        List<Component> lore = new java.util.ArrayList<>();
        int blockX = (result.x() << 4) + 8;
        int blockZ = (result.z() << 4) + 8;
        lore.add(loreValue("Entities", item(String.valueOf(result.counts().total()), CUSTOM)));
        lore.add(loreValue("World", item(result.world().getName(), NamedTextColor.WHITE)));
        lore.add(loreValue("Centre", item(blockX + ", " + blockZ, NamedTextColor.WHITE)));
        lore.add(Component.empty());

        // Who is rendering it (first 8 names)
        List<String> names = result.renderedBy();
        lore.add(item("Rendered by (" + names.size() + "):", NamedTextColor.GRAY));
        for (String name : names.subList(0, Math.min(8, names.size()))) {
            lore.add(item(" " + name, CUSTOM));
        }
        if (names.size() > 8) {
            lore.add(item(" +" + (names.size() - 8) + " more", NamedTextColor.GRAY));
        }
        lore.add(Component.empty());
        lore.add(item("Entities:", NamedTextColor.GRAY));
        for (Map.Entry<EntityType, Integer> entry : result.counts().top(6)) {
            lore.add(item(" " + entry.getValue() + " ", CUSTOM)
                    .append(Component.translatable(entry.getKey(), NamedTextColor.WHITE))
                    .decoration(TextDecoration.ITALIC, false));
        }
        int more = result.counts().typeCount() - Math.min(6, result.counts().typeCount());
        if (more > 0) {
            lore.add(item(" +" + more + " more types", NamedTextColor.GRAY));
        }
        lore.add(Component.empty());
        lore.add(item("Click to teleport.", NamedTextColor.WHITE));
        return lore;
    }

    public static Component laggyChunkOtherWorld(String world, String player) {
        return CHUNKS_PREFIX.append(white("That chunk is in "))
                .append(value(world))
                .append(white(", teleporting to "))
                .append(value(player))
                .append(white(" who is rendering it."));
    }

    // Lag alerts (staff)
    public static Component lagAlert(World world, int chunkX, int chunkZ, EntityCounts counts) {
        return chunkTeleport(CHUNKS_PREFIX
                .append(white("Chunk "))
                .append(value(chunkX + ", " + chunkZ))
                .append(white(" in "))
                .append(value(world.getName()))
                .append(white(" has "))
                .append(value(counts.total()))
                .append(white(" entities.")),
                world, chunkX, chunkZ, counts);
    }

    public static Component moreLagAlerts(int more) {
        return CHUNKS_PREFIX.append(white("... and ")).append(value(more)).append(white(" more laggy chunks. Use "))
                .append(value("/laggychunks")).append(white(" to see them all."));
    }

    /** Hover: the top entity types, then where clicking teleports (the server's /tp, so only in your own world). */
    private static Component chunkTeleport(Component line, World world, int chunkX, int chunkZ, EntityCounts counts) {
        int blockX = (chunkX << 4) + 8;
        int blockZ = (chunkZ << 4) + 8;
        Component hover = breakdownLines(counts, 8)
                .append(Component.newline())
                .append(Component.newline())
                .append(white("Click to teleport to "))
                .append(value(blockX + ", " + blockZ))
                .append(Component.newline())
                .append(Component.text("You need to be in " + world.getName() + ".", NamedTextColor.GRAY));
        return line
                .hoverEvent(HoverEvent.showText(hover))
                .clickEvent(ClickEvent.runCommand("/tp " + blockX + " ~ " + blockZ));
    }

    // ---------------------------------------------------------------
    // /reboot (same look as it had in CyberSurvival)
    // ---------------------------------------------------------------

    public static final Sound SOUND_REBOOT_WARNING = Sound.sound(Key.key("block.note_block.bell"), Sound.Source.BLOCK, 100F, 1F);

    public static Component rebootWarning(int seconds) {
        return Component.text()
                .append(Component.text("⚠ Server rebooting in ", NamedTextColor.DARK_RED, TextDecoration.BOLD))
                .append(Component.text(String.valueOf(seconds), NamedTextColor.RED))
                .append(Component.text(seconds == 1 ? " second ⚠" : " seconds ⚠", NamedTextColor.DARK_RED, TextDecoration.BOLD))
                .build();
    }

    public static final Component REBOOT_FROZEN = PREFIX.append(Component.text(
            "You can't do that while the server is rebooting.", NamedTextColor.RED));

    /** Shown (and resent) every second of the last seconds before a reboot. */
    public static Title rebootFreezeTitle(int seconds) {
        return Title.title(
                Component.text("Server Rebooting", NamedTextColor.DARK_RED, TextDecoration.BOLD),
                white("Do not move - ").append(Component.text(String.valueOf(seconds), NamedTextColor.RED))
                        .append(white(seconds == 1 ? " second" : " seconds")),
                Title.Times.times(Duration.ZERO, Duration.ofMillis(1500), Duration.ofMillis(250))
        );
    }

    public static final Component REBOOT_ALREADY_RUNNING = PREFIX.append(Component.text("A reboot is already in progress.", NamedTextColor.RED));
    public static final Component REBOOT_NOT_RUNNING = PREFIX.append(Component.text("There is no reboot to cancel.", NamedTextColor.RED));
    public static final Component REBOOT_CANCELLED = PREFIX.append(white("The server reboot has been cancelled."));

    public static Component usageReboot(String label) {
        return Component.text("Usage: /" + label + " [cancel]", NamedTextColor.RED);
    }

    // ---------------------------------------------------------------
    // /maintenance
    // ---------------------------------------------------------------

    public static final Component MAINTENANCE_PREFIX = prefix("MAINTENANCE");

    public static final Component MAINTENANCE_KICK = Component.text()
            .append(Component.text("Cyber", CUSTOM, TextDecoration.BOLD))
            .append(Component.newline())
            .append(Component.newline())
            .append(white("The server is in maintenance."))
            .append(Component.newline())
            .append(Component.text("Check back soon!", NamedTextColor.GRAY))
            .build();


    public static final Component USE_MAINTENANCE = MAINTENANCE_PREFIX
            .append(white("The vanilla whitelist isn't used. Use "))
            .append(value("/maintenance"))
            .append(white(" to turn maintenance on/off and add or remove players."));

    public static Component usageMaintenance(String label) {
        return Component.text("Usage: /" + label + " <on|off|add|remove|list> [player]", NamedTextColor.RED);
    }

    private static Component onOff(boolean enabled) {
        return enabled ? Component.text("on", NamedTextColor.GREEN) : Component.text("off", NamedTextColor.RED);
    }

    public static Component maintenanceStatus(boolean enabled, int players) {
        return MAINTENANCE_PREFIX.append(white("Maintenance is ")).append(onOff(enabled))
                .append(white(" (")).append(value(players)).append(white(players == 1 ? " added player)." : " added players)."));
    }

    public static Component maintenanceAlready(boolean enabled) {
        return MAINTENANCE_PREFIX.append(Component.text("Maintenance is already " + (enabled ? "on" : "off") + ".", NamedTextColor.RED));
    }

    public static Component maintenanceToggled(boolean enabled, int kicked) {
        Component message = MAINTENANCE_PREFIX.append(white("Maintenance is now ")).append(onOff(enabled)).append(white("."));
        if (enabled && kicked > 0) {
            message = message.append(white(" Kicked ")).append(value(kicked)).append(white(kicked == 1 ? " player." : " players."));
        }
        return message;
    }

    public static Component maintenanceList(java.util.Collection<String> names) {
        if (names.isEmpty()) {
            return MAINTENANCE_PREFIX.append(white("No players are added. Staff can always join."));
        }
        return MAINTENANCE_PREFIX.append(white("Added players (" + names.size() + "): "))
                .append(value(String.join(", ", names)));
    }

    public static Component maintenanceAdded(String name, boolean added) {
        return added
                ? MAINTENANCE_PREFIX.append(value(name)).append(white(" can now join during maintenance."))
                : MAINTENANCE_PREFIX.append(Component.text(name + " is already added.", NamedTextColor.RED));
    }

    public static Component maintenanceRemoved(String name) {
        return MAINTENANCE_PREFIX.append(value(name)).append(white(" can no longer join during maintenance."));
    }

    public static Component maintenanceNotAdded(String name) {
        return MAINTENANCE_PREFIX.append(Component.text(name + " isn't added.", NamedTextColor.RED));
    }

    public static Component maintenanceUnknownPlayer(String name) {
        return MAINTENANCE_PREFIX.append(Component.text("Could not find a Minecraft account called " + name + ".", NamedTextColor.RED));
    }

    // ---------------------------------------------------------------
    // /lag
    // ---------------------------------------------------------------

    public static final Component LAG_HEADER = PREFIX.append(white("Server performance:"));

    private static TextColor tpsColor(double tps) {
        return tps >= 18 ? NamedTextColor.GREEN : tps >= 15 ? NamedTextColor.YELLOW : NamedTextColor.RED;
    }

    public static Component lagTps(double[] tps) {
        Component line = Component.empty();
        for (int i = 0; i < Math.min(3, tps.length); i++) {
            double value = Math.min(20.0, tps[i]);
            if (i > 0) {
                line = line.append(Component.text(", ", NamedTextColor.DARK_GRAY));
            }
            line = line.append(Component.text(String.format("%.1f", value), tpsColor(value)));
        }
        return statusLine("TPS (1m, 5m, 15m)", line);
    }

    public static Component lagMspt(double mspt) {
        TextColor color = mspt <= 40 ? NamedTextColor.GREEN : mspt <= 50 ? NamedTextColor.YELLOW : NamedTextColor.RED;
        return statusLine("MSPT", Component.text(String.format("%.1f", mspt), color));
    }

    public static Component lagMemory(long usedMb, long maxMb) {
        double ratio = maxMb == 0 ? 0 : (double) usedMb / maxMb;
        TextColor color = ratio < 0.7 ? NamedTextColor.GREEN : ratio < 0.9 ? NamedTextColor.YELLOW : NamedTextColor.RED;
        return statusLine("Memory", Component.text(usedMb + "MB", color).append(Component.text(" / " + maxMb + "MB", NamedTextColor.GRAY)));
    }

    public static Component lagWorld(String world, int chunks, EntityCounts counts, int players) {
        return statusLine(world, value(chunks).append(white(" chunks, "))
                .append(value(counts.total())).append(white(" entities, "))
                .append(value(players)).append(white(players == 1 ? " player" : " players")))
                .hoverEvent(HoverEvent.showText(breakdownLines(counts, 10)));
    }

    public static Component lagTotal(int chunks, int entities) {
        return statusLine("Total", value(chunks).append(white(" chunks, ")).append(value(entities)).append(white(" entities")));
    }

    public static Component lagNextClear(int seconds) {
        return statusLine("Next entity clear", value(formatTime(seconds)));
    }

    // ---------------------------------------------------------------
    // Entity type breakdowns
    // ---------------------------------------------------------------

    private static final int BREAKDOWN_TYPES = 5;

    /** e.g. "120 Item, 40 Zombie, 12 Arrow and 3 more types" (names are translated for each player). */
    public static Component breakdown(EntityCounts counts) {
        Component line = Component.text(" • ", NamedTextColor.DARK_GRAY);
        List<Map.Entry<EntityType, Integer>> top = counts.top(BREAKDOWN_TYPES);
        for (int i = 0; i < top.size(); i++) {
            if (i > 0) {
                line = line.append(Component.text(", ", NamedTextColor.DARK_GRAY));
            }
            line = line.append(value(top.get(i).getValue())).append(Component.text(" "))
                    .append(Component.translatable(top.get(i).getKey(), NamedTextColor.WHITE));
        }
        int more = counts.typeCount() - top.size();
        if (more > 0) {
            line = line.append(Component.text(" and " + more + " more " + (more == 1 ? "type" : "types"), NamedTextColor.GRAY));
        }
        return line;
    }

    /** One type per line, for hovers. */
    private static Component breakdownLines(EntityCounts counts, int limit) {
        Component lines = Component.text("Entities:", NamedTextColor.GRAY);
        for (Map.Entry<EntityType, Integer> entry : counts.top(limit)) {
            lines = lines.append(Component.newline())
                    .append(value(entry.getValue()))
                    .append(Component.text(" "))
                    .append(Component.translatable(entry.getKey(), NamedTextColor.WHITE));
        }
        int more = counts.typeCount() - Math.min(limit, counts.typeCount());
        if (more > 0) {
            lines = lines.append(Component.newline()).append(Component.text("+" + more + " more types", NamedTextColor.GRAY));
        }
        return lines;
    }

    /** Console version of breakdown. */
    public static String plainBreakdown(EntityCounts counts) {
        StringBuilder builder = new StringBuilder();
        for (Map.Entry<EntityType, Integer> entry : counts.top(BREAKDOWN_TYPES)) {
            if (!builder.isEmpty()) {
                builder.append(", ");
            }
            builder.append(entry.getValue()).append(' ').append(entry.getKey().name().toLowerCase());
        }
        return builder.toString();
    }

    // ---------------------------------------------------------------
    // /lostitems
    // ---------------------------------------------------------------

    public static final Component LOST_ITEMS_DISABLED = CLEAR_PREFIX.append(Component.text("Lost items are disabled.", NamedTextColor.RED));
    public static final Component LOST_ITEM_INVENTORY_FULL = CLEAR_PREFIX.append(Component.text("Your inventory is full.", NamedTextColor.RED));
    public static final Component LOST_ITEM_OWNER_OFFLINE = CLEAR_PREFIX.append(Component.text(
            "Whoever dropped this item is unknown or offline. Left click to take it instead.", NamedTextColor.RED));
    public static final Component LOST_ITEM_GONE = CLEAR_PREFIX.append(Component.text(
            "That item was already taken or has expired.", NamedTextColor.RED));

    public static final Component LOST_ITEMS_PREVIOUS = item("Previous Page", CUSTOM);
    public static final Component LOST_ITEMS_NEXT = item("Next Page", CUSTOM);
    public static final Component LOST_ITEMS_INFO_NAME = item("Lost Items", CUSTOM).decorate(TextDecoration.BOLD);

    public static Component usageLostItems(String label) {
        return Component.text("Usage: /" + label + " [player]", NamedTextColor.RED);
    }

    public static Component playerNotFound(String name) {
        return CLEAR_PREFIX.append(Component.text("Player " + name + " has never joined.", NamedTextColor.RED));
    }

    public static Component lostItemsTitle(String filterName) {
        return Component.text(filterName == null ? "Lost Items" : "Lost Items - " + filterName, CUSTOM);
    }

    public static List<Component> lostItemsInfoLore(int count, int page, int pages, long keepMinutes) {
        return List.of(
                loreValue("Items", value(count)),
                loreValue("Page", value(page + "/" + pages)),
                item("Items are kept for " + keepMinutes + " minutes after a clear.", NamedTextColor.GRAY)
        );
    }

    public static List<Component> lostItemLore(LostItem lost) {
        String droppedBy = lost.droppedBy() == null ? null : Bukkit.getOfflinePlayer(lost.droppedBy()).getName();
        Component dropper = droppedBy == null
                ? item("Unknown", NamedTextColor.GRAY)
                : item(droppedBy, CUSTOM).append(lost.death() ? item(" (death)", NamedTextColor.RED) : Component.empty());
        long minutes = (System.currentTimeMillis() - lost.clearedAt()) / 60_000L;
        return List.of(
                loreValue("Dropped by", dropper),
                loreValue("Location", item(lost.world() + " " + lost.x() + ", " + lost.y() + ", " + lost.z(), NamedTextColor.WHITE)),
                loreValue("Cleared", item(minutes < 1 ? "Just now" : minutes + "m ago", NamedTextColor.WHITE)),
                Component.empty(),
                item("Left click to take.", NamedTextColor.WHITE),
                item(droppedBy == null ? "Owner unknown, can't be given back." : "Right click to give back to " + droppedBy + ".",
                        droppedBy == null ? NamedTextColor.GRAY : NamedTextColor.WHITE)
        );
    }

    private static Component itemName(ItemStack item) {
        return Component.text(item.getAmount() + "x ", CUSTOM).append(item.effectiveName().colorIfAbsent(CUSTOM));
    }

    public static Component lostItemTaken(ItemStack item) {
        return CLEAR_PREFIX.append(white("You took ")).append(itemName(item)).append(white("."));
    }

    public static Component lostItemRefunded(ItemStack item, String receiver) {
        return CLEAR_PREFIX.append(white("Gave ")).append(itemName(item)).append(white(" back to "))
                .append(value(receiver)).append(white("."));
    }

    public static Component lostItemReturned(ItemStack item) {
        return CLEAR_PREFIX.append(white("Staff returned ")).append(itemName(item))
                .append(white(" that was removed by an entity clear."));
    }

    public static Component lostItemOwnerFull(String owner) {
        return CLEAR_PREFIX.append(Component.text(owner + "'s inventory is full.", NamedTextColor.RED));
    }

    // ---------------------------------------------------------------
    // /server menu (copied from CyberHub's server selector)
    // ---------------------------------------------------------------

    public static final Component SERVER_PREFIX = prefix("SERVER");

    public static final Component SERVER_MENU_TITLE = item("Server Selector", CUSTOM).decorate(TextDecoration.BOLD);

    public static final Component SERVER_MENU_SURVIVAL_NAME = item("Survival", CUSTOM).decorate(TextDecoration.BOLD);
    public static final List<Component> SERVER_MENU_SURVIVAL_LORE = List.of(
            item("Click here to join Cyber Survival.", NamedTextColor.WHITE)
    );

    public static final Component SERVER_MENU_HUB_NAME = item("Hub", NamedTextColor.WHITE).decorate(TextDecoration.BOLD);
    public static final List<Component> SERVER_MENU_HUB_LORE = List.of(
            item("Click to go to the lobby.", NamedTextColor.WHITE)
    );

    public static final Component SERVER_MENU_UNAVAILABLE_NAME = item("UNAVAILABLE", NamedTextColor.RED).decorate(TextDecoration.BOLD);

    public static Component serverConnecting(String server) {
        return SERVER_PREFIX
                .append(white("Sending you to "))
                .append(value(server))
                .append(white("..."));
    }

    // ---------------------------------------------------------------
    // /clearlag safemobs menu
    // ---------------------------------------------------------------

    public static final Component SAFE_MOBS_TITLE = Component.text("Safe Mobs", CUSTOM);

    public static Component safeMobName(EntityType type) {
        return Component.translatable(type.translationKey(), CUSTOM).decoration(TextDecoration.ITALIC, false);
    }

    public static final List<Component> SAFE_MOB_LORE = List.of(
            item("Never removed by entity clears.", NamedTextColor.WHITE)
    );

    public static final Component SAFE_MOBS_NONE = CLEAR_PREFIX.append(white("No mobs are safe from entity clears."));

    private static Component item(String text, TextColor color) {
        return Component.text(text, color).decoration(TextDecoration.ITALIC, false);
    }

    private static Component loreValue(String label, Component value) {
        return item(label + ": ", NamedTextColor.GRAY).append(value).decoration(TextDecoration.ITALIC, false);
    }
}
