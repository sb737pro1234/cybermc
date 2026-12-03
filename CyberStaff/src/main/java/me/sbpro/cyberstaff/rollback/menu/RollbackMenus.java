package me.sbpro.cyberstaff.rollback.menu;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import me.sbpro.cyberstaff.CyberStaff;
import me.sbpro.cyberstaff.Messages;
import me.sbpro.cyberstaff.rollback.Backup;
import me.sbpro.cyberstaff.rollback.BackupStorage;
import me.sbpro.cyberstaff.rollback.LogType;
import me.sbpro.cyberstaff.rollback.RollbackManager;
import me.sbpro.cyberstaff.util.PlayerLookup;
import me.sbpro.cyberstaff.util.TextInput;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.ShulkerBox;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.logging.Level;

/**
 * Inventory rollback menus (from InventoryRollbackPlus):
 *
 *   Player list (like /players): online players, then everyone else with backups (newest first)
 *   Types dialog: Deaths / Joins / Quits / World Changes / Force Saves (+ Force Backup Now)
 *   Backup list: that type's backups, newest first
 *   Backup: the items + export to shulkers, overwrite inventory, teleport, ender chest, health & hunger, XP
 *   Ender chest: its items + restore ender chest
 *
 * Permissions: cyber.staff.rollback to look, .restore to restore or take items, .teleport to teleport.
 * Staff mode isn't needed.
 */
public final class RollbackMenus {

    public static final String PERMISSION = "cyber.staff.rollback";
    public static final String PERMISSION_RESTORE = "cyber.staff.rollback.restore";
    public static final String PERMISSION_TELEPORT = "cyber.staff.rollback.teleport";
    public static final String PERMISSION_FORCE = "cyber.staff.rollback.forcebackup";

    private static final int BUTTON_WIDTH = 150;
    private static final int BODY_WIDTH = 320;

    private final CyberStaff plugin;
    private final RollbackManager manager;

    public RollbackMenus(CyberStaff plugin, RollbackManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    private boolean allowed(Player viewer) {
        if (viewer.hasPermission(PERMISSION)) {
            return true;
        }
        viewer.sendMessage(Messages.NO_PERMISSION);
        return false;
    }

    private void loadFailed(Player viewer, String what, Throwable throwable) {
        plugin.getLogger().log(Level.WARNING, "Could not load " + what, throwable);
        viewer.sendMessage(Messages.ROLLBACK_LOAD_ERROR);
    }

    // ================================================================
    //                          PLAYER LIST
    // ================================================================

    /** @param back where Esc goes (e.g. the staff hub), or null to just close */
    public void openPlayers(Player viewer, int requestedPage, Runnable back) {
        if (!allowed(viewer)) {
            return;
        }
        manager.storage().players().whenComplete((summaries, throwable) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (!viewer.isOnline()) {
                return;
            }
            if (throwable != null) {
                loadFailed(viewer, "the backed up players", throwable);
                return;
            }
            showPlayers(viewer, requestedPage, back, entries(viewer, summaries));
        }));
    }

    /** Online players A-Z, then everyone else with backups, newest backup first. */
    private List<RollbackPlayersHolder.Entry> entries(Player viewer, Map<UUID, BackupStorage.Summary> summaries) {
        List<RollbackPlayersHolder.Entry> online = new ArrayList<>();
        Set<UUID> listed = new HashSet<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (viewer.canSee(player)) {
                online.add(new RollbackPlayersHolder.Entry(player.getUniqueId(), player.getName(), true,
                        summaries.get(player.getUniqueId())));
                listed.add(player.getUniqueId());
            }
        }
        online.sort(Comparator.comparing(RollbackPlayersHolder.Entry::name, String.CASE_INSENSITIVE_ORDER));

        List<RollbackPlayersHolder.Entry> offline = new ArrayList<>();
        summaries.forEach((uuid, summary) -> {
            if (!listed.contains(uuid)) {
                offline.add(new RollbackPlayersHolder.Entry(uuid, nameOf(uuid), false, summary));
            }
        });
        offline.sort(Comparator.comparingLong((RollbackPlayersHolder.Entry entry) -> entry.summary().latest()).reversed());

        online.addAll(offline);
        return online;
    }

    private static String nameOf(UUID uuid) {
        String name = Bukkit.getOfflinePlayer(uuid).getName();
        return name != null ? name : uuid.toString().substring(0, 8);
    }

    private void showPlayers(Player viewer, int requestedPage, Runnable back, List<RollbackPlayersHolder.Entry> players) {
        int lastPage = Math.max(0, (players.size() - 1) / RollbackPlayersHolder.PER_PAGE);
        int page = Math.max(0, Math.min(requestedPage, lastPage));
        RollbackPlayersHolder holder = new RollbackPlayersHolder(page, players, back);
        Inventory inventory = Bukkit.createInventory(holder, 54, Messages.rollbackPlayersTitle(page + 1));
        holder.setInventory(inventory);

        for (int slot = 0; slot < RollbackPlayersHolder.PER_PAGE; slot++) {
            RollbackPlayersHolder.Entry entry = holder.playerAt(slot);
            if (entry == null) {
                break;
            }
            inventory.setItem(slot, head(entry));
        }

        if (page > 0) {
            inventory.setItem(RollbackPlayersHolder.SLOT_PREVIOUS, item(Material.ARROW, Messages.SUS_PREVIOUS_PAGE, List.of()));
        }
        inventory.setItem(RollbackPlayersHolder.SLOT_SEARCH, item(Material.NAME_TAG, Messages.ROLLBACK_SEARCH_ITEM,
                List.of(Messages.ROLLBACK_SEARCH_LORE)));
        inventory.setItem(RollbackPlayersHolder.SLOT_PAGE, item(Material.BOOK, Messages.susPage(page + 1, lastPage + 1),
                List.of(Messages.playersCount(players.size()))));
        if (page < lastPage) {
            inventory.setItem(RollbackPlayersHolder.SLOT_NEXT, item(Material.ARROW, Messages.SUS_NEXT_PAGE, List.of()));
        }
        viewer.openInventory(inventory);
    }

    private ItemStack head(RollbackPlayersHolder.Entry entry) {
        ItemStack skull = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) skull.getItemMeta();
        OfflinePlayer owner = Bukkit.getOfflinePlayer(entry.uuid());
        meta.setOwningPlayer(owner);
        meta.displayName(entry.online() ? Messages.susPlayerName(entry.name()) : Messages.playersCleanName(entry.name()));

        List<Component> lore = new ArrayList<>();
        lore.add(Messages.headOnline(entry.online()));
        BackupStorage.Summary summary = entry.summary();
        lore.add(Messages.rollbackHeadBackups(summary == null ? 0 : summary.count()));
        if (summary != null) {
            lore.add(Messages.rollbackHeadLatest(manager.config().formatTime(summary.latest())));
        }
        lore.add(Component.empty());
        lore.add(Messages.ROLLBACK_HEAD_CLICK);
        meta.lore(lore);
        skull.setItemMeta(meta);
        skull.setData(DataComponentTypes.TOOLTIP_DISPLAY, TooltipDisplay.tooltipDisplay()
                .addHiddenComponents(DataComponentTypes.PROFILE)
                .build());
        return skull;
    }

    /** Find Player: type a name (online or not) to open their backups. */
    void search(Player viewer, int page, Runnable back) {
        viewer.closeInventory();
        Runnable reopen = () -> openPlayers(viewer, page, back);
        TextInput.open(plugin, viewer, Messages.ROLLBACK_SEARCH_TITLE, Messages.ROLLBACK_SEARCH_LABEL, "", 16,
                name -> PlayerLookup.find(plugin, name).whenComplete((result, throwable) ->
                        Bukkit.getScheduler().runTask(plugin, () -> {
                            if (!viewer.isOnline()) {
                                return;
                            }
                            if (throwable != null || result == null || !result.found()) {
                                viewer.sendMessage(Messages.PLAYER_NOT_FOUND);
                                reopen.run();
                                return;
                            }
                            openTypes(viewer, new RollbackTarget(result.uuid(), result.name(), reopen));
                        })),
                reopen);
    }

    // ================================================================
    //                          TYPES DIALOG
    // ================================================================

    public void openTypes(Player viewer, RollbackTarget target) {
        if (!allowed(viewer)) {
            return;
        }
        manager.storage().counts(target.uuid()).whenComplete((counts, throwable) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (!viewer.isOnline()) {
                return;
            }
            if (throwable != null) {
                loadFailed(viewer, "backups of " + target.name(), throwable);
                return;
            }
            viewer.closeInventory();
            viewer.showDialog(typesDialog(viewer, target, counts));
        }));
    }

    private Dialog typesDialog(Player viewer, RollbackTarget target, Map<LogType, Integer> counts) {
        Player online = Bukkit.getPlayer(target.uuid());
        int total = counts.values().stream().mapToInt(Integer::intValue).sum();

        List<ActionButton> buttons = new ArrayList<>();
        for (LogType type : LogType.values()) {
            int count = counts.getOrDefault(type, 0);
            buttons.add(button(type.label() + " (" + count + ")", "Backups taken on " + when(type) + ".", staff -> {
                if (count == 0) {
                    staff.sendMessage(Messages.rollbackNoBackups(target.name(), type.label()));
                    return;
                }
                staff.closeDialog();
                openList(staff, target, type, 0);
            }));
        }
        if (online != null && viewer.hasPermission(PERMISSION_FORCE)) {
            buttons.add(ActionButton.create(Messages.ROLLBACK_FORCE_BUTTON, Messages.susDialogTooltip("Save a backup of them right now."),
                    BUTTON_WIDTH, click(staff -> forceSave(staff, target))));
        }

        Runnable back = target.back();
        ActionButton exit = back == null
                ? ActionButton.create(Messages.GUIDE_CLOSE, null, BUTTON_WIDTH, click(Player::closeDialog))
                : ActionButton.create(Messages.SUS_DIALOG_BACK, null, BUTTON_WIDTH, click(staff -> {
                    staff.closeDialog();
                    back.run();
                }));

        DialogBase base = DialogBase.builder(Messages.rollbackTypesTitle(target.name()))
                .canCloseWithEscape(true)
                .pause(false)
                .afterAction(DialogBase.DialogAfterAction.NONE)
                .body(List.of(DialogBody.plainMessage(Messages.rollbackTypesBody(target.name(), online != null, total), BODY_WIDTH)))
                .build();
        return Dialog.create(factory -> factory.empty().base(base).type(DialogType.multiAction(buttons, exit, 2)));
    }

    private static String when(LogType type) {
        return switch (type) {
            case DEATH -> "death";
            case JOIN -> "join";
            case QUIT -> "leave";
            case WORLD_CHANGE -> "world change";
            case FORCE -> "/ir forcebackup";
        };
    }

    private void forceSave(Player staff, RollbackTarget target) {
        Player online = Bukkit.getPlayer(target.uuid());
        if (online == null) {
            staff.sendMessage(Messages.rollbackNotOnline(target.name()));
            return;
        }
        var saving = manager.save(online, LogType.FORCE, null);
        if (saving == null) {
            staff.sendMessage(Messages.rollbackForceSkipped(online.getName()));
            return;
        }
        saving.whenComplete((ignored, throwable) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (!staff.isOnline()) {
                return;
            }
            staff.sendMessage(throwable == null ? Messages.rollbackForceSaved(online.getName())
                    : Messages.rollbackForceFailed(online.getName()));
            openTypes(staff, target);
        }));
    }

    // ================================================================
    //                          BACKUP LIST
    // ================================================================

    public void openList(Player viewer, RollbackTarget target, LogType type, int requestedPage) {
        if (!allowed(viewer)) {
            return;
        }
        manager.storage().timestamps(target.uuid(), type).thenCompose(times -> {
            int lastPage = Math.max(0, (times.size() - 1) / RollbackListHolder.PER_PAGE);
            RollbackListHolder holder = new RollbackListHolder(this, target, type,
                    Math.max(0, Math.min(requestedPage, lastPage)), times);
            return manager.storage().load(target.uuid(), type, holder.onPage())
                    .thenApply(backups -> Map.entry(holder, backups));
        }).whenComplete((loaded, throwable) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (!viewer.isOnline()) {
                return;
            }
            if (throwable != null) {
                loadFailed(viewer, "backups of " + target.name(), throwable);
                return;
            }
            RollbackListHolder holder = loaded.getKey();
            if (holder.count() == 0) {
                viewer.sendMessage(Messages.rollbackNoBackups(target.name(), type.label()));
                openTypes(viewer, target);
                return;
            }
            showList(viewer, holder, loaded.getValue());
        }));
    }

    private void showList(Player viewer, RollbackListHolder holder, List<Backup> backups) {
        Inventory inventory = Bukkit.createInventory(holder, 54,
                Messages.rollbackListTitle(holder.type().label(), holder.target().name()));
        holder.setInventory(inventory);

        Map<Long, Backup> byTime = new java.util.HashMap<>();
        backups.forEach(backup -> byTime.put(backup.timestamp(), backup));
        for (int slot = 0; slot < RollbackListHolder.PER_PAGE; slot++) {
            Long timestamp = holder.timestampAt(slot);
            if (timestamp == null) {
                break;
            }
            Backup backup = byTime.get(timestamp);
            List<Component> lore = new ArrayList<>(backup == null ? List.of() : details(backup));
            lore.add(Component.empty());
            lore.add(Messages.ROLLBACK_ENTRY_CLICK);
            inventory.setItem(slot, item(holder.type().icon(),
                    Messages.rollbackEntryName(manager.config().formatTime(timestamp)), lore));
        }

        int page = holder.page();
        if (page > 0) {
            inventory.setItem(RollbackListHolder.SLOT_PREVIOUS, item(Material.ARROW, Messages.SUS_PREVIOUS_PAGE, List.of()));
        }
        inventory.setItem(RollbackListHolder.SLOT_BACK, item(Material.BARRIER, Messages.SUS_BACK, List.of()));
        inventory.setItem(RollbackListHolder.SLOT_PAGE, item(Material.BOOK, Messages.susPage(page + 1, holder.lastPage() + 1),
                List.of(Messages.rollbackBackupsCount(holder.count()))));
        if (page < holder.lastPage()) {
            inventory.setItem(RollbackListHolder.SLOT_NEXT, item(Material.ARROW, Messages.SUS_NEXT_PAGE, List.of()));
        }
        viewer.openInventory(inventory);
    }

    /** World, X, Y, Z and the death reason. */
    private static List<Component> details(Backup backup) {
        List<Component> lore = new ArrayList<>();
        lore.add(Messages.rollbackDetail("World", backup.world() == null ? "Unknown" : backup.world()));
        lore.add(Messages.rollbackDetail("X", coordinate(backup.x())));
        lore.add(Messages.rollbackDetail("Y", coordinate(backup.y())));
        lore.add(Messages.rollbackDetail("Z", coordinate(backup.z())));
        if (backup.deathReason() != null) {
            lore.add(Messages.rollbackDetail("Death reason", backup.deathReason()));
        }
        return lore;
    }

    private static String coordinate(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    // ================================================================
    //                             BACKUP
    // ================================================================

    public void openBackup(Player viewer, RollbackTarget target, LogType type, long timestamp, int listPage) {
        if (!allowed(viewer)) {
            return;
        }
        manager.storage().load(target.uuid(), type, timestamp).whenComplete((backup, throwable) ->
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (!viewer.isOnline()) {
                        return;
                    }
                    if (throwable != null || backup == null) {
                        loadFailed(viewer, "backup " + timestamp + " of " + target.name(), throwable);
                        return;
                    }
                    Backup.Items items;
                    try {
                        items = backup.items();
                    } catch (IOException | RuntimeException exception) {
                        loadFailed(viewer, "the items in backup " + timestamp + " of " + target.name(), exception);
                        return;
                    }
                    showBackup(viewer, target, backup, items, listPage);
                }));
    }

    public void showBackup(Player viewer, RollbackTarget target, Backup backup, Backup.Items items, int listPage) {
        RollbackBackupHolder holder = new RollbackBackupHolder(this, target, backup, items, listPage);
        Inventory inventory = Bukkit.createInventory(holder, 54, Messages.rollbackBackupTitle(target.name()));
        holder.setInventory(inventory);

        // Rows 1-3: main inventory, row 4: hotbar
        for (int slot = 9; slot < 36; slot++) {
            inventory.setItem(slot - 9, copy(items.storage()[slot]));
        }
        for (int slot = 0; slot < 9; slot++) {
            inventory.setItem(27 + slot, copy(items.storage()[slot]));
        }
        // Row 5: helmet, chestplate, leggings, boots (saved boots first), off hand
        for (int i = 0; i < 4; i++) {
            inventory.setItem(36 + i, copy(items.armour()[3 - i]));
        }
        inventory.setItem(40, copy(items.offHand()));
        ItemStack filler = filler();
        for (int slot = 41; slot < 45; slot++) {
            inventory.setItem(slot, filler);
        }

        boolean online = Bukkit.getPlayer(target.uuid()) != null;
        inventory.setItem(RollbackBackupHolder.SLOT_BACK, item(Material.BARRIER, Messages.SUS_BACK, List.of()));
        inventory.setItem(RollbackBackupHolder.SLOT_SHULKERS, item(Material.SHULKER_BOX, Messages.ROLLBACK_SHULKERS_ITEM,
                Messages.ROLLBACK_SHULKERS_LORE));
        inventory.setItem(RollbackBackupHolder.SLOT_OVERWRITE, item(Material.LAVA_BUCKET, Messages.ROLLBACK_OVERWRITE_ITEM,
                withOnline(Messages.ROLLBACK_OVERWRITE_LORE, online)));

        List<Component> teleportLore = details(backup);
        teleportLore.add(Messages.rollbackDetail("Time", manager.config().formatTime(backup.timestamp())));
        teleportLore.add(Component.empty());
        teleportLore.add(Messages.ROLLBACK_TELEPORT_LORE);
        inventory.setItem(RollbackBackupHolder.SLOT_TELEPORT, item(Material.ENDER_PEARL, Messages.ROLLBACK_TELEPORT_ITEM, teleportLore));

        inventory.setItem(RollbackBackupHolder.SLOT_ENDER_CHEST, item(Material.ENDER_CHEST, Messages.ROLLBACK_ENDER_CHEST_ITEM,
                List.of(Messages.rollbackDetail("Items", String.valueOf(countItems(items.enderChest()))),
                        Messages.ROLLBACK_ENDER_CHEST_LORE)));

        String health = backup.health() <= 0 ? "Full (they died)"
                : String.format(Locale.ROOT, "%.1f", backup.health() / 2) + " hearts";
        inventory.setItem(RollbackBackupHolder.SLOT_HEALTH, item(Material.GLISTERING_MELON_SLICE, Messages.ROLLBACK_HEALTH_ITEM,
                withOnline(List.of(Messages.rollbackDetail("Health", health),
                        Messages.rollbackDetail("Hunger", backup.hunger() + "/20")), online)));

        inventory.setItem(RollbackBackupHolder.SLOT_XP, item(Material.EXPERIENCE_BOTTLE, Messages.ROLLBACK_XP_ITEM,
                withOnline(List.of(Messages.rollbackDetail("Level", String.valueOf(backup.level()))), online)));

        viewer.openInventory(inventory);
    }

    void showEnderChest(Player viewer, RollbackBackupHolder backup) {
        RollbackEnderChestHolder holder = new RollbackEnderChestHolder(this, backup);
        Inventory inventory = Bukkit.createInventory(holder, RollbackEnderChestHolder.SIZE,
                Messages.rollbackEnderChestTitle(backup.target().name()));
        holder.setInventory(inventory);

        ItemStack[] items = backup.items().enderChest();
        for (int slot = 0; slot < Math.min(RollbackEnderChestHolder.ITEM_SLOTS, items.length); slot++) {
            inventory.setItem(slot, copy(items[slot]));
        }
        boolean online = Bukkit.getPlayer(backup.target().uuid()) != null;
        inventory.setItem(RollbackEnderChestHolder.SLOT_BACK, item(Material.BARRIER, Messages.SUS_BACK, List.of()));
        inventory.setItem(RollbackEnderChestHolder.SLOT_RESTORE, item(Material.ENDER_CHEST, Messages.ROLLBACK_RESTORE_ENDER_CHEST_ITEM,
                withOnline(List.of(Messages.ROLLBACK_RESTORE_ENDER_CHEST_LORE), online)));
        viewer.openInventory(inventory);
    }

    private static List<Component> withOnline(List<Component> lore, boolean online) {
        if (online) {
            return lore;
        }
        List<Component> withLine = new ArrayList<>(lore);
        withLine.add(Messages.ROLLBACK_NEEDS_ONLINE);
        return withLine;
    }

    // ================================================================
    //                            ACTIONS
    // ================================================================

    /** The target if they're online, otherwise tells the staff member and returns null. */
    private static Player onlineTarget(Player staff, RollbackTarget target) {
        Player online = Bukkit.getPlayer(target.uuid());
        if (online == null) {
            staff.sendMessage(Messages.rollbackNotOnline(target.name()));
        }
        return online;
    }

    private static boolean can(Player staff, String permission) {
        if (staff.hasPermission(permission)) {
            return true;
        }
        staff.sendMessage(Messages.NO_PERMISSION);
        return false;
    }

    void confirmOverwrite(Player staff, RollbackBackupHolder holder) {
        if (!can(staff, PERMISSION_RESTORE) || onlineTarget(staff, holder.target()) == null) {
            return;
        }
        Runnable reopen = () -> showBackup(staff, holder.target(), holder.backup(), holder.items(), holder.listPage());
        confirm(staff, Messages.ROLLBACK_OVERWRITE_TITLE, "inventory", holder, () -> {
            Player online = onlineTarget(staff, holder.target());
            if (online == null) {
                return;
            }
            Backup.Items items = holder.items();
            PlayerInventory inventory = online.getInventory();
            inventory.setStorageContents(copies(items.storage()));
            inventory.setArmorContents(copies(items.armour()));
            inventory.setItemInOffHand(copy(items.offHand()));
            restored(staff, online, "inventory", Sound.ITEM_ARMOR_EQUIP_GENERIC);
        }, reopen);
    }

    void confirmEnderChest(Player staff, RollbackEnderChestHolder holder) {
        RollbackBackupHolder backup = holder.backup();
        if (!can(staff, PERMISSION_RESTORE) || onlineTarget(staff, backup.target()) == null) {
            return;
        }
        Runnable reopen = () -> showEnderChest(staff, backup);
        confirm(staff, Messages.ROLLBACK_ENDER_CHEST_TITLE, "ender chest", backup, () -> {
            Player online = onlineTarget(staff, backup.target());
            if (online == null) {
                return;
            }
            Inventory enderChest = online.getEnderChest();
            ItemStack[] items = backup.items().enderChest();
            enderChest.clear();
            for (int slot = 0; slot < Math.min(enderChest.getSize(), items.length); slot++) {
                enderChest.setItem(slot, copy(items[slot]));
            }
            restored(staff, online, "ender chest", Sound.BLOCK_ENDER_CHEST_OPEN);
        }, reopen);
    }

    /** Health, hunger and saturation. A death backup (0 health) restores full health. */
    void restoreHealth(Player staff, RollbackBackupHolder holder) {
        if (!can(staff, PERMISSION_RESTORE)) {
            return;
        }
        Player online = onlineTarget(staff, holder.target());
        if (online == null) {
            return;
        }
        Backup backup = holder.backup();
        AttributeInstance maxHealth = online.getAttribute(Attribute.MAX_HEALTH);
        double max = maxHealth != null ? maxHealth.getValue() : 20;
        online.setHealth(backup.health() <= 0 ? max : Math.min(backup.health(), max));
        int food = Math.max(0, Math.min(20, backup.hunger()));
        online.setFoodLevel(food);
        online.setSaturation(Math.max(0, Math.min(food, backup.saturation())));
        restored(staff, online, "health and hunger", Sound.ENTITY_GENERIC_EAT);
    }

    void restoreXp(Player staff, RollbackBackupHolder holder) {
        if (!can(staff, PERMISSION_RESTORE)) {
            return;
        }
        Player online = onlineTarget(staff, holder.target());
        if (online == null) {
            return;
        }
        Backup backup = holder.backup();
        int level = Math.max(0, backup.level());
        float progress = (float) Math.max(0, Math.min(0.9999, backup.xp() - backup.level()));
        online.setLevel(level);
        online.setExp(progress);
        staff.sendMessage(Messages.rollbackXpRestored(online.getName(), level));
        if (!online.equals(staff)) {
            online.sendMessage(Messages.rollbackXpRestoredPlayer(staff.getName(), level));
        }
        staff.playSound(staff.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f);
    }

    private static void restored(Player staff, Player target, String what, Sound sound) {
        staff.sendMessage(Messages.rollbackRestored(what, target.getName()));
        if (!target.equals(staff)) {
            target.sendMessage(Messages.rollbackRestoredPlayer(what, staff.getName()));
        }
        staff.playSound(staff.getLocation(), sound, 1f, 1f);
    }

    void teleport(Player staff, RollbackBackupHolder holder) {
        if (!can(staff, PERMISSION_TELEPORT)) {
            return;
        }
        Backup backup = holder.backup();
        Location location = backup.location();
        if (location == null) {
            staff.sendMessage(Messages.rollbackInvalidWorld(backup.world() == null ? "Unknown" : backup.world()));
            return;
        }
        staff.closeInventory();
        if (Bukkit.getPluginManager().isPluginEnabled("CyberTeleport")) {
            TeleportHook.teleport(staff, location);
        } else {
            staff.teleport(location);
            staff.sendMessage(Messages.ROLLBACK_TELEPORTED);
        }
    }

    /**
     * Gives the staff member the backup in shulker boxes: the first has the hotbar, armour and off hand,
     * the second the main inventory, then the ender chest (27 items a box).
     */
    void exportShulkers(Player staff, RollbackBackupHolder holder) {
        if (!can(staff, PERMISSION_RESTORE)) {
            return;
        }
        Backup.Items items = holder.items();
        List<ItemStack> boxes = new ArrayList<>();

        List<ItemStack> first = new ArrayList<>();
        for (int slot = 0; slot < 9; slot++) {
            first.add(items.storage()[slot]);
        }
        for (int i = 3; i >= 0; i--) {
            first.add(items.armour()[i]);
        }
        first.add(items.offHand());
        addBox(boxes, first, "First Shulker Box", "Has the hotbar, armour and off hand.");

        List<ItemStack> second = new ArrayList<>();
        for (int slot = 9; slot < 36; slot++) {
            second.add(items.storage()[slot]);
        }
        addBox(boxes, second, "Second Shulker Box", "Has the main inventory.");

        ItemStack[] enderChest = items.enderChest();
        int enderBoxes = (enderChest.length + 26) / 27;
        for (int box = 0; box < enderBoxes; box++) {
            List<ItemStack> contents = new ArrayList<>();
            for (int slot = box * 27; slot < Math.min(enderChest.length, box * 27 + 27); slot++) {
                contents.add(enderChest[slot]);
            }
            String name = "Ender Chest Shulker Box" + (enderBoxes > 1 ? " (#" + (box + 1) + ")" : "");
            addBox(boxes, contents, name, "Has the ender chest.");
        }

        if (boxes.isEmpty()) {
            staff.sendMessage(Messages.ROLLBACK_NOTHING_TO_EXPORT);
            return;
        }
        Map<Integer, ItemStack> leftover = staff.getInventory().addItem(boxes.toArray(ItemStack[]::new));
        leftover.values().forEach(box -> staff.getWorld().dropItemNaturally(staff.getLocation(), box));
        staff.sendMessage(Messages.ROLLBACK_EXPORTED);
        if (!leftover.isEmpty()) {
            staff.sendMessage(Messages.ROLLBACK_EXPORTED_DROPPED);
        }
        staff.playSound(staff.getLocation(), Sound.BLOCK_SHULKER_BOX_CLOSE, 1f, 1f);
    }

    /** Adds a named shulker box holding these items, unless they're all empty. */
    private static void addBox(List<ItemStack> boxes, List<ItemStack> contents, String name, String lore) {
        if (countItems(contents.toArray(ItemStack[]::new)) == 0) {
            return;
        }
        ItemStack box = new ItemStack(Material.SHULKER_BOX);
        BlockStateMeta meta = (BlockStateMeta) box.getItemMeta();
        ShulkerBox state = (ShulkerBox) meta.getBlockState();
        for (int slot = 0; slot < contents.size() && slot < 27; slot++) {
            state.getInventory().setItem(slot, copy(contents.get(slot)));
        }
        meta.setBlockState(state);
        meta.displayName(Messages.rollbackShulkerName(name));
        meta.lore(List.of(Messages.rollbackShulkerLore(lore)));
        box.setItemMeta(meta);
        boxes.add(box);
    }

    // ================================================================
    //                            DIALOGS
    // ================================================================

    /** "This replaces X's <what> with the backup from <time>" - Restore runs {@code action}, both reopen the menu. */
    private void confirm(Player staff, Component title, String what, RollbackBackupHolder holder,
                         Runnable action, Runnable reopen) {
        String time = manager.config().formatTime(holder.backup().timestamp());
        ActionButton yes = ActionButton.create(Messages.ROLLBACK_CONFIRM, null, BUTTON_WIDTH, click(player -> {
            player.closeDialog();
            action.run();
            reopen.run();
        }));
        ActionButton no = ActionButton.create(Messages.ROLLBACK_CANCEL, null, BUTTON_WIDTH, click(player -> {
            player.closeDialog();
            reopen.run();
        }));
        DialogBase base = DialogBase.builder(title)
                .canCloseWithEscape(true)
                .pause(false)
                .afterAction(DialogBase.DialogAfterAction.NONE)
                .body(List.of(DialogBody.plainMessage(Messages.rollbackConfirmBody(what, holder.target().name(), time), BODY_WIDTH)))
                .build();
        Dialog dialog = Dialog.create(factory -> factory.empty().base(base).type(DialogType.confirmation(yes, no)));

        staff.closeInventory();
        // Next tick: a dialog opened while an inventory is closing can be dropped.
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (staff.isOnline()) {
                staff.showDialog(dialog);
            }
        });
    }

    private static ActionButton button(String label, String tooltip, Consumer<Player> action) {
        return ActionButton.create(Messages.susDialogButton(label), Messages.susDialogTooltip(tooltip), BUTTON_WIDTH, click(action));
    }

    private static DialogAction click(Consumer<Player> action) {
        return DialogAction.customClick(
                (response, audience) -> {
                    if (audience instanceof Player player) {
                        action.accept(player);
                    }
                },
                ClickCallback.Options.builder().uses(ClickCallback.UNLIMITED_USES).build()
        );
    }

    // ================================================================
    //                             ITEMS
    // ================================================================

    private static ItemStack copy(ItemStack item) {
        return item == null || item.isEmpty() ? null : item.clone();
    }

    private static ItemStack[] copies(ItemStack[] items) {
        ItemStack[] copies = new ItemStack[items.length];
        for (int i = 0; i < items.length; i++) {
            copies[i] = copy(items[i]);
        }
        return copies;
    }

    private static int countItems(ItemStack[] items) {
        int count = 0;
        for (ItemStack item : items) {
            if (item != null && !item.isEmpty()) {
                count++;
            }
        }
        return count;
    }

    private static ItemStack item(Material material, Component name, List<Component> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(name);
        if (!lore.isEmpty()) {
            meta.lore(lore);
        }
        item.setItemMeta(meta);
        return item;
    }

    /** Hidden tooltip, so it never stacks with a normal gray pane. */
    private static ItemStack filler() {
        ItemStack item = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta meta = item.getItemMeta();
        meta.setHideTooltip(true);
        item.setItemMeta(meta);
        return item;
    }
}
