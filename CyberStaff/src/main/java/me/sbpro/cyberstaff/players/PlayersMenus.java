package me.sbpro.cyberstaff.players;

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
import me.sbpro.cyberstaff.anticheat.Flag;
import me.sbpro.cyberstaff.anticheat.FlagManager;
import me.sbpro.cyberstaff.anticheat.FlagSummary;
import me.sbpro.cyberstaff.punishment.OffenceRecord;
import me.sbpro.cyberstaff.report.Report;
import me.sbpro.cyberstaff.rollback.menu.RollbackTarget;
import me.sbpro.cyberstaff.sus.SusNote;
import me.sbpro.cyberstaff.sus.SusNoteMenuHolder;
import me.sbpro.cyberstaff.sus.SusPlayer;
import me.sbpro.cyberstaff.util.MenuReturn;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.logging.Level;

/**
 * /players (/check, /view, /staff): one place for SUS reasons, reports, anticheat flags and punishments.
 *
 *   List: every player with SUS reasons, reports or flags (most first) + Add SUS Reason / Take Action
 *   Player dialog:
 *     [View Inventory]  [View Ender Chest]
 *     [Spectate]        [Freeze]
 *     [View Reports]    [View SUS Reasons]
 *     [View Flags]      [View Offences]
 *     [Punish]          [Inventory Rollback]
 *     [Back]
 *   Each "View" opens its own dialog with that list and its buttons.
 */
public final class PlayersMenus {

    public static final String PERMISSION = "cyber.staff";

    private static final int BUTTON_WIDTH = 150;
    private static final int BODY_WIDTH = 340;
    private static final int MAX_LINES = 15;

    private final CyberStaff plugin;

    public PlayersMenus(CyberStaff plugin) {
        this.plugin = plugin;
    }

    // ================================================================
    //                             LIST
    // ================================================================

    /** Staff mode is needed to manage players. */
    private boolean allowed(Player viewer) {
        return plugin.getStaffModeManager().require(viewer);
    }

    /** Reloads SUS notes first (other servers may have added some), then opens the list. */
    public void refreshAndOpenList(Player viewer) {
        if (!allowed(viewer)) {
            return;
        }
        plugin.getSusManager().refreshAll().whenComplete((ignored, throwable) ->
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (!viewer.isOnline()) {
                        return;
                    }
                    if (throwable != null) {
                        plugin.getLogger().log(Level.WARNING, "Failed to load SUS players", throwable);
                        viewer.sendMessage(Messages.DATABASE_ERROR);
                        return;
                    }
                    openList(viewer, 0);
                }));
    }

    /** Loads the active punishments of the players on this page, then shows it. */
    public void openList(Player viewer, int requestedPage) {
        if (!allowed(viewer)) {
            return;
        }
        List<PlayersMenuHolder.Entry> players = listedPlayers(viewer, sortOf(viewer));

        PlayersMenuHolder probe = new PlayersMenuHolder(0, players);
        int page = Math.max(0, Math.min(requestedPage, probe.lastPage()));
        PlayersMenuHolder holder = new PlayersMenuHolder(page, players);

        List<PlayersMenuHolder.Entry> onPage = new ArrayList<>();
        for (int slot = 0; slot < PlayersMenuHolder.PER_PAGE; slot++) {
            PlayersMenuHolder.Entry entry = holder.playerAt(slot);
            if (entry == null) {
                break;
            }
            onPage.add(entry);
        }

        Map<UUID, CompletableFuture<OffenceRecord>> lookups = new LinkedHashMap<>();
        for (PlayersMenuHolder.Entry entry : onPage) {
            lookups.put(entry.uuid(), plugin.getPunishmentManager().getActivePunishment(entry.uuid())
                    .exceptionally(throwable -> null));
        }

        CompletableFuture.allOf(lookups.values().toArray(CompletableFuture[]::new)).whenComplete((ignored, throwable) ->
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (!viewer.isOnline()) {
                        return;
                    }
                    Inventory inventory = Bukkit.createInventory(holder, 54, Messages.playersTitle(page + 1));
                    holder.setInventory(inventory);

                    for (int slot = 0; slot < onPage.size(); slot++) {
                        PlayersMenuHolder.Entry entry = onPage.get(slot);
                        OffenceRecord active = lookups.get(entry.uuid()).getNow(null);
                        inventory.setItem(slot, head(entry, active != null && active.enforceable() ? active : null));
                    }
                    bottomRow(viewer, inventory, holder, players.size());
                    viewer.openInventory(inventory);
                }));
    }

    private void bottomRow(Player viewer, Inventory inventory, PlayersMenuHolder holder, int count) {
        int page = holder.page();
        if (page > 0) {
            inventory.setItem(PlayersMenuHolder.SLOT_PREVIOUS, item(Material.ARROW, Messages.SUS_PREVIOUS_PAGE, List.of()));
        }
        if (viewer.hasPermission("cyber.staff.sus.add")) {
            inventory.setItem(PlayersMenuHolder.SLOT_ADD_SUS, item(Material.LIME_DYE, Messages.SUS_ADD_NOTE_ITEM,
                    List.of(Messages.SUS_ADD_NOTE_LORE)));
        }
        inventory.setItem(PlayersMenuHolder.SLOT_SORT, item(sortOf(viewer).icon(), Messages.SORT_ITEM, sortLore(viewer)));
        inventory.setItem(PlayersMenuHolder.SLOT_PAGE, item(Material.BOOK, Messages.susPage(page + 1, holder.lastPage() + 1),
                List.of(Messages.playersCount(count))));
        inventory.setItem(PlayersMenuHolder.SLOT_TAKE_ACTION, item(Material.IRON_SWORD, Messages.TAKE_ACTION_ITEM,
                List.of(Messages.TAKE_ACTION_LORE)));
        if (page < holder.lastPage()) {
            inventory.setItem(PlayersMenuHolder.SLOT_NEXT, item(Material.ARROW, Messages.SUS_NEXT_PAGE, List.of()));
        }
    }

    // ---------------------------------------------------------------- sorting

    private final Map<UUID, PlayersSort> sorts = new HashMap<>();

    public PlayersSort sortOf(Player viewer) {
        return sorts.getOrDefault(viewer.getUniqueId(), PlayersSort.LIKELIHOOD);
    }

    public void setSort(Player viewer, PlayersSort sort) {
        sorts.put(viewer.getUniqueId(), sort);
    }

    /** Left click: next sort. Right click: previous sort. */
    public void cycleSort(Player viewer, boolean backwards) {
        PlayersSort[] values = PlayersSort.values();
        int index = sortOf(viewer).ordinal() + (backwards ? -1 : 1);
        setSort(viewer, values[(index + values.length) % values.length]);
    }

    /** Sort button lore: every sort, the current one highlighted. */
    private List<Component> sortLore(Player viewer) {
        PlayersSort current = sortOf(viewer);
        List<Component> lore = new ArrayList<>();
        for (PlayersSort sort : PlayersSort.values()) {
            lore.add(Messages.sortLine(sort.label(), sort == current));
        }
        lore.add(Component.empty());
        lore.add(Messages.SORT_ITEM_LORE);
        return lore;
    }
    // ---------------------------------------------------------------- who's listed

    /**
     * Everyone online, plus offline players with SUS reasons, reports or flags.
     * Online players with none of those always go at the bottom (grey).
     */
    private List<PlayersMenuHolder.Entry> listedPlayers(Player viewer, PlayersSort sort) {
        Map<UUID, String> names = new LinkedHashMap<>();
        plugin.getSusManager().getPlayers().forEach(sus -> names.put(sus.uuid(), sus.name()));
        plugin.getReportManager().reportedPlayers().forEach(names::putIfAbsent);
        plugin.getFlagManager().flaggedPlayers().forEach(flagged -> names.putIfAbsent(flagged.uuid(), flagged.name()));
        Set<UUID> withData = new HashSet<>(names.keySet());

        for (Player online : Bukkit.getOnlinePlayers()) {
            if (viewer.canSee(online)) {
                names.put(online.getUniqueId(), online.getName());
            }
        }

        List<PlayersMenuHolder.Entry> flagged = new ArrayList<>();
        List<PlayersMenuHolder.Entry> clean = new ArrayList<>();
        names.forEach((uuid, name) -> {
            if (withData.contains(uuid)) {
                flagged.add(new PlayersMenuHolder.Entry(uuid, name, false));
            } else {
                clean.add(new PlayersMenuHolder.Entry(uuid, name, true));
            }
        });

        Comparator<PlayersMenuHolder.Entry> byName =
                Comparator.comparing(PlayersMenuHolder.Entry::name, String.CASE_INSENSITIVE_ORDER);
        Comparator<PlayersMenuHolder.Entry> byLikelihood =
                Comparator.comparingInt((PlayersMenuHolder.Entry entry) -> likelihood(entry.uuid())).reversed();

        Comparator<PlayersMenuHolder.Entry> order = switch (sort) {
            case LIKELIHOOD -> byLikelihood.thenComparing(byName);
            case FLAGS -> Comparator.comparingInt((PlayersMenuHolder.Entry entry) -> flagCount(entry.uuid())).reversed()
                    .thenComparing(byLikelihood).thenComparing(byName);
            case REPORTS -> Comparator.comparingInt((PlayersMenuHolder.Entry entry) ->
                            plugin.getReportManager().reportsFor(entry.uuid()).size()).reversed()
                    .thenComparing(byLikelihood).thenComparing(byName);
            case NAME -> byName;
            case ONLINE -> Comparator.comparing((PlayersMenuHolder.Entry entry) -> Bukkit.getPlayer(entry.uuid()) == null)
                    .thenComparing(byLikelihood).thenComparing(byName);
        };

        flagged.sort(order);
        clean.sort(byName);
        flagged.addAll(clean);
        return flagged;
    }

    /** 0-99% from their SUS notes, reports and flags. */
    public int likelihood(UUID uuid) {
        return Likelihood.percent(sus(uuid, "").notes(), plugin.getReportManager().reportsFor(uuid),
                plugin.getFlagManager().summary(uuid));
    }

    private int flagCount(UUID uuid) {
        FlagSummary flags = plugin.getFlagManager().summary(uuid);
        return flags != null ? flags.total() : 0;
    }

    private ItemStack head(PlayersMenuHolder.Entry entry, OffenceRecord active) {
        ItemStack skull = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) skull.getItemMeta();
        meta.setOwningPlayer(Bukkit.getOfflinePlayer(entry.uuid()));
        meta.displayName(entry.clean() ? Messages.playersCleanName(entry.name()) : Messages.susPlayerName(entry.name()));

        boolean online = Bukkit.getPlayer(entry.uuid()) != null;
        List<Component> lore = new ArrayList<>();
        lore.add(Messages.headOnline(online));
        lore.add(Messages.headPunishment(active));

        if (!entry.clean()) {
            lore.add(Messages.headLikelihood(likelihood(entry.uuid())));
            lore.add(Component.empty());

            SusPlayer sus = sus(entry.uuid(), entry.name());
            if (!sus.notes().isEmpty()) {
                lore.add(Messages.SUS_NOTES_HEADER);
                sus.notes().forEach(note -> lore.add(Messages.susHeadNote(note)));
                lore.add(Component.empty());
            }

            Map<String, Integer> reports = plugin.getReportManager().countsFor(entry.uuid());
            if (!reports.isEmpty()) {
                lore.add(Messages.SUS_REPORTS_HEADER);
                reports.forEach((reason, count) -> lore.add(Messages.susReportCount(reason, count)));
                lore.add(Component.empty());
            }

            Map<String, Integer> flags = plugin.getFlagManager().countsFor(entry.uuid());
            if (!flags.isEmpty()) {
                lore.add(Messages.SUS_FLAGS_HEADER);
                flags.forEach((check, count) -> lore.add(Messages.susReportCount(check, count)));
                lore.add(Component.empty());
            }
        } else {
            lore.add(Component.empty());
        }

        lore.add(Messages.SUS_LORE_MANAGE);
        meta.lore(lore);
        skull.setItemMeta(meta);
        skull.setData(DataComponentTypes.TOOLTIP_DISPLAY, TooltipDisplay.tooltipDisplay()
                .addHiddenComponents(DataComponentTypes.PROFILE)
                .build());
        return skull;
    }
    // ================================================================
    //                          PLAYER DIALOG
    // ================================================================

    /** Loads their active punishment, then shows the player dialog. */
    public void openPlayer(Player viewer, UUID uuid, String name) {
        if (!allowed(viewer)) {
            return;
        }
        viewer.closeInventory();
        plugin.getPunishmentManager().getActivePunishment(uuid).whenComplete((active, throwable) ->
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (!viewer.isOnline()) {
                        return;
                    }
                    if (throwable != null) {
                        plugin.getLogger().log(Level.WARNING, "Could not load punishment for " + name, throwable);
                    }
                    OffenceRecord enforceable = active != null && active.enforceable() ? active : null;
                    viewer.showDialog(playerDialog(viewer, uuid, name, enforceable));
                }));
    }

    private Dialog playerDialog(Player viewer, UUID uuid, String name, OffenceRecord active) {
        Player online = Bukkit.getPlayer(uuid);
        if (online != null && !viewer.canSee(online)) {
            online = null;
        }
        boolean isOnline = online != null;
        boolean frozen = isOnline && plugin.getFreezeManager().isFrozen(online);
        String targetName = isOnline ? online.getName() : name;

        int susCount = sus(uuid, targetName).notes().size();
        int reportCount = plugin.getReportManager().reportsFor(uuid).size();
        FlagSummary flags = plugin.getFlagManager().summary(uuid);
        int flagCount = flags != null ? flags.total() : 0;

        List<ActionButton> buttons = new ArrayList<>();

        buttons.add(onlineButton("View Inventory", "Open their inventory (/invsee).", isOnline, staff -> {
            staff.closeDialog();
            MenuReturn.open(staff, () -> staff.performCommand("invsee " + targetName), () -> openPlayer(staff, uuid, targetName));
        }));
        buttons.add(onlineButton("View Ender Chest", "Open their ender chest.", isOnline, staff -> {
            staff.closeDialog();
            MenuReturn.open(staff, () -> staff.performCommand("enderchest " + targetName), () -> openPlayer(staff, uuid, targetName));
        }));
        buttons.add(onlineButton("Spectate", "Spectate this player (/spectate).", isOnline, staff -> {
            staff.closeDialog();
            staff.performCommand("spectate " + targetName);
        }));
        buttons.add(onlineButton(frozen ? "Unfreeze" : "Freeze",
                frozen ? "Let them move and act again." : "Stop them doing anything except chat.", isOnline, staff -> {
                    staff.performCommand("freeze " + targetName);
                    openPlayer(staff, uuid, targetName);
                }));

        buttons.add(button("View Reports (" + reportCount + ")", "Their reports; add or clear reports.",
                staff -> openReports(staff, uuid, targetName)));
        buttons.add(button("View SUS Reasons (" + susCount + ")", "Their SUS reasons; add, change or remove them.",
                staff -> openSus(staff, uuid, targetName)));
        buttons.add(button("View Flags (" + flagCount + ")", "Their anticheat flags.",
                staff -> openFlags(staff, uuid, targetName)));
        buttons.add(button("View Offences", "Their active punishment and offence history.",
                staff -> openOffences(staff, uuid, targetName)));
        buttons.add(button("Punish", "Pick a reason and punish them (/offend).", staff -> {
            staff.closeDialog();
            if (staff.hasPermission("cyber.staff") && plugin.getStaffModeManager().require(staff)) {
                plugin.getOffendMenus().openReasons(staff, uuid, targetName, 0, () -> openPlayer(staff, uuid, targetName));
            }
        }));
        buttons.add(button("Inventory Rollback", "Their inventory backups; restore items, health and XP.", staff -> {
            staff.closeDialog();
            plugin.getRollbackMenus().openTypes(staff,
                    new RollbackTarget(uuid, targetName, () -> openPlayer(staff, uuid, targetName)));
        }));

        ActionButton back = ActionButton.create(Messages.SUS_DIALOG_BACK, null, BUTTON_WIDTH, click(staff -> {
            staff.closeDialog();
            openList(staff, 0);
        }));

        return dialog(Messages.inspectTitle(targetName),
                Messages.playerDialogBody(isOnline, frozen, active, likelihood(uuid), susCount, reportCount, flagCount),
                buttons, back);
    }

    // ================================================================
    //                            REPORTS
    // ================================================================

    public void openReports(Player viewer, UUID uuid, String name) {
        if (!allowed(viewer)) {
            return;
        }
        if (!viewer.hasPermission("cyber.staff.reports")) {
            viewer.sendMessage(Messages.NO_PERMISSION);
            return;
        }

        List<Report> reports = new ArrayList<>(plugin.getReportManager().reportsFor(uuid));
        Collections.reverse(reports); // newest first

        var body = Component.text();
        if (reports.isEmpty()) {
            body.append(Messages.INSPECT_NO_REPORTS);
        } else {
            body.append(Messages.inspectReportsHeader(reports.size()));
            for (int i = 0; i < reports.size() && i < MAX_LINES; i++) {
                body.append(Component.newline()).append(Messages.reportLoreLine(reports.get(i)));
            }
            if (reports.size() > MAX_LINES) {
                body.append(Component.newline()).append(Messages.reportsMore(reports.size() - MAX_LINES));
            }
        }

        List<ActionButton> buttons = new ArrayList<>();
        buttons.add(button("Add Report", "Report them yourself.", staff -> {
            staff.closeDialog();
            if (staff.getUniqueId().equals(uuid)) {
                staff.sendMessage(Messages.REPORT_SELF);
                return;
            }
            MenuReturn.open(staff, () -> plugin.getReportMenus().openQuick(staff, uuid, name), () -> openReports(staff, uuid, name));
        }));
        if (!reports.isEmpty()) {
            int count = reports.size();
            buttons.add(button("Clear Reports", "Remove all " + count + " reports on them.", staff -> {
                if (!staff.hasPermission("cyber.staff.reports.clear")) {
                    staff.sendMessage(Messages.NO_PERMISSION);
                    return;
                }
                staff.showDialog(confirm(Messages.CLEAR_REPORTS_TITLE, Messages.clearReportsBody(name, count),
                        () -> plugin.getReportManager().clear(uuid),
                        removed -> Messages.reportsCleared(name, removed),
                        staff2 -> openReports(staff2, uuid, name),
                        uuid, name));
            }));
        }

        viewer.showDialog(dialog(Messages.inspectSubTitle(name, "Reports"), body.build(), buttons, backTo(uuid, name)));
    }

    // ================================================================
    //                          SUS REASONS
    // ================================================================

    public void openSus(Player viewer, UUID uuid, String name) {
        if (!allowed(viewer)) {
            return;
        }
        if (!viewer.hasPermission("cyber.staff.sus")
                && !viewer.hasPermission("cyber.staff.sus.add")
                && !viewer.hasPermission("cyber.staff.sus.remove")) {
            viewer.sendMessage(Messages.NO_PERMISSION);
            return;
        }
        viewer.closeInventory();

        SusPlayer sus = sus(uuid, name);

        List<ActionButton> buttons = new ArrayList<>();
        buttons.add(button("Add SUS Reason", "Add a reason and how sure you are.", staff -> {
            if (!staff.hasPermission("cyber.staff.sus.add")) {
                staff.sendMessage(Messages.NO_PERMISSION);
                return;
            }
            staff.closeDialog();
            plugin.getSusMenus().openAddReasonMenu(staff, sus);
        }));
        buttons.add(button("Change Confidence", "Change how sure you are about your reasons.", staff -> {
            if (!staff.hasPermission("cyber.staff.sus.add")) {
                staff.sendMessage(Messages.NO_PERMISSION);
                return;
            }
            staff.closeDialog();
            plugin.getSusMenus().openNoteMenu(staff, sus, SusNoteMenuHolder.Mode.CONFIDENCE);
        }));
        buttons.add(button("Remove SUS Reason", "Remove one of their SUS reasons.", staff -> {
            if (!staff.hasPermission("cyber.staff.sus.remove")) {
                staff.sendMessage(Messages.NO_PERMISSION);
                return;
            }
            staff.closeDialog();
            plugin.getSusMenus().openNoteMenu(staff, sus, SusNoteMenuHolder.Mode.REMOVE);
        }));
        if (!sus.notes().isEmpty()) {
            int count = sus.notes().size();
            buttons.add(button("Clear All", "Remove all " + count + " SUS reasons on them.", staff -> {
                if (!staff.hasPermission("cyber.staff.sus.remove")) {
                    staff.sendMessage(Messages.NO_PERMISSION);
                    return;
                }
                staff.showDialog(confirm(Messages.CLEAR_SUS_TITLE, Messages.clearSusBody(name, count),
                        () -> clearSus(sus),
                        removed -> Messages.susCleared(name, removed),
                        staff2 -> openSus(staff2, uuid, name),
                        uuid, name));
            }));
        }

        viewer.showDialog(dialog(Messages.inspectSubTitle(name, "SUS Reasons"),
                Messages.susDialogBody(sus.notes()), buttons, backTo(uuid, name)));
    }

    private CompletableFuture<Integer> clearSus(SusPlayer sus) {
        List<CompletableFuture<Boolean>> removals = new ArrayList<>();
        for (SusNote note : sus.notes()) {
            removals.add(plugin.getSusManager().removeNoteById(sus.uuid(), note.susId()));
        }
        return CompletableFuture.allOf(removals.toArray(CompletableFuture[]::new))
                .thenApply(ignored -> (int) removals.stream().filter(future -> Boolean.TRUE.equals(future.join())).count());
    }

    // ================================================================
    //                             FLAGS
    // ================================================================

    public void openFlags(Player viewer, UUID uuid, String name) {
        if (!allowed(viewer)) {
            return;
        }
        if (!viewer.hasPermission(FlagManager.PERMISSION_VIEW)) {
            viewer.sendMessage(Messages.NO_PERMISSION);
            return;
        }
        viewer.closeInventory();

        plugin.getFlagManager().recent(uuid, 12).whenComplete((recent, throwable) ->
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (!viewer.isOnline()) {
                        return;
                    }
                    if (throwable != null) {
                        plugin.getLogger().log(Level.WARNING, "Could not load flags for " + name, throwable);
                        viewer.sendMessage(Messages.DATABASE_ERROR);
                        return;
                    }
                    viewer.showDialog(flagsDialog(uuid, name, recent));
                }));
    }

    private Dialog flagsDialog(UUID uuid, String name, List<Flag> recent) {
        FlagSummary summary = plugin.getFlagManager().summary(uuid);

        List<ActionButton> buttons = new ArrayList<>();
        if (summary != null) {
            int count = summary.total();
            buttons.add(button("Clear Flags", "Remove all " + count + " flags on them.", staff -> {
                if (!staff.hasPermission(FlagManager.PERMISSION_CLEAR)) {
                    staff.sendMessage(Messages.NO_PERMISSION);
                    return;
                }
                staff.showDialog(confirm(Messages.CLEAR_FLAGS_TITLE, Messages.clearFlagsBody(name, count),
                        () -> plugin.getFlagManager().clear(uuid),
                        removed -> Messages.flagsCleared(name, removed),
                        staff2 -> openFlags(staff2, uuid, name),
                        uuid, name));
            }));
        }

        return dialog(Messages.flagsDialogTitle(name), Messages.flagsDialogBody(summary, recent), buttons, backTo(uuid, name));
    }

    // ================================================================
    //                            OFFENCES
    // ================================================================

    public void openOffences(Player viewer, UUID uuid, String name) {
        if (!allowed(viewer)) {
            return;
        }
        if (!viewer.hasPermission("cyber.staff.check")) {
            viewer.sendMessage(Messages.NO_PERMISSION);
            return;
        }
        viewer.closeInventory();

        plugin.getPunishmentManager().getHistory(uuid).whenComplete((history, throwable) ->
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (!viewer.isOnline()) {
                        return;
                    }
                    if (throwable != null) {
                        viewer.sendMessage(Messages.DATABASE_ERROR);
                        return;
                    }
                    viewer.showDialog(offencesDialog(uuid, name, history));
                }));
    }

    private Dialog offencesDialog(UUID uuid, String name, List<OffenceRecord> history) {
        List<OffenceRecord> newestFirst = new ArrayList<>(history);
        newestFirst.sort(Comparator.comparing(OffenceRecord::startedAt).reversed());

        OffenceRecord active = newestFirst.stream().filter(OffenceRecord::enforceable).findFirst().orElse(null);

        var body = Component.text().append(Messages.offencesActive(active));
        if (newestFirst.isEmpty()) {
            body.append(Component.newline()).append(Component.newline()).append(Messages.OFFENCE_HISTORY_EMPTY);
        } else {
            body.append(Component.newline()).append(Component.newline())
                    .append(Messages.offencesHistoryHeader(newestFirst.size()));
            for (int i = 0; i < newestFirst.size() && i < MAX_LINES; i++) {
                body.append(Component.newline()).append(Messages.offenceLine(newestFirst.get(i)));
            }
            if (newestFirst.size() > MAX_LINES) {
                body.append(Component.newline()).append(Messages.reportsMore(newestFirst.size() - MAX_LINES));
            }
        }

        List<ActionButton> buttons = new ArrayList<>();
        if (active != null) {
            buttons.add(button("Remove Punishment", "Remove their active punishment (keeps the history).", staff -> {
                staff.closeDialog();
                staff.performCommand("offence remove " + name);
            }));
        }
        if (!newestFirst.isEmpty()) {
            buttons.add(button("Reset History", "Delete their whole offence history.", staff -> {
                if (!staff.hasPermission("cyber.staff.reset")) {
                    staff.sendMessage(Messages.NO_PERMISSION);
                    return;
                }
                staff.showDialog(resetConfirm(uuid, name));
            }));
        }

        return dialog(Messages.inspectSubTitle(name, "Offences"), body.build(), buttons, backTo(uuid, name));
    }

    private Dialog resetConfirm(UUID uuid, String name) {
        ActionButton yes = ActionButton.create(Messages.CLEAR_REPORTS_YES, null, BUTTON_WIDTH, click(staff -> {
            staff.closeDialog();
            staff.performCommand("offence reset " + name);
        }));
        ActionButton no = ActionButton.create(Messages.CLEAR_REPORTS_NO, null, BUTTON_WIDTH,
                click(staff -> openOffences(staff, uuid, name)));

        return Dialog.create(factory -> factory.empty()
                .base(base(Messages.RESET_HISTORY_TITLE, Messages.resetHistoryBody(name), 300))
                .type(DialogType.confirmation(yes, no)));
    }

    // ================================================================
    //                            HELPERS
    // ================================================================

    /** Their SUS notes (empty if none). */
    private SusPlayer sus(UUID uuid, String name) {
        SusPlayer cached = plugin.getSusManager().getPlayer(uuid);
        return cached != null ? cached : new SusPlayer(uuid, name, List.of());
    }

    /** Yes/No: runs the removal, tells the staff member, then goes back. */
    private Dialog confirm(Component title, Component body,
                           java.util.function.Supplier<CompletableFuture<Integer>> action,
                           java.util.function.Function<Integer, Component> done,
                           Consumer<Player> onNo, UUID uuid, String name) {

        ActionButton yes = ActionButton.create(Messages.CLEAR_REPORTS_YES, null, BUTTON_WIDTH, click(staff ->
                action.get().whenComplete((removed, throwable) -> Bukkit.getScheduler().runTask(plugin, () -> {
                    if (throwable != null) {
                        plugin.getLogger().log(Level.WARNING, "Could not clear data for " + name, throwable);
                        staff.sendMessage(Messages.DATABASE_ERROR);
                        return;
                    }
                    staff.sendMessage(done.apply(removed));
                    openPlayer(staff, uuid, name);
                }))));

        ActionButton no = ActionButton.create(Messages.CLEAR_REPORTS_NO, null, BUTTON_WIDTH, click(onNo));

        return Dialog.create(factory -> factory.empty()
                .base(base(title, body, 300))
                .type(DialogType.confirmation(yes, no)));
    }

    private ActionButton backTo(UUID uuid, String name) {
        return ActionButton.create(Messages.SUS_DIALOG_BACK, null, BUTTON_WIDTH, click(staff -> openPlayer(staff, uuid, name)));
    }

    private Dialog dialog(Component title, Component body, List<ActionButton> buttons, ActionButton exit) {
        DialogType type = buttons.isEmpty()
                ? DialogType.notice(exit)
                : DialogType.multiAction(buttons, exit, 2);
        return Dialog.create(factory -> factory.empty()
                .base(base(title, body, BODY_WIDTH))
                .type(type));
    }

    private static DialogBase base(Component title, Component body, int width) {
        return DialogBase.builder(title)
                .canCloseWithEscape(true)
                .pause(false)
                .afterAction(DialogBase.DialogAfterAction.NONE)
                .body(List.of(DialogBody.plainMessage(body, width)))
                .build();
    }

    private static ActionButton button(String label, String tooltip, Consumer<Player> action) {
        return ActionButton.create(Messages.susDialogButton(label), Messages.susDialogTooltip(tooltip),
                BUTTON_WIDTH, click(action));
    }

    /** Greyed out with no action while the target is offline. */
    private static ActionButton onlineButton(String label, String tooltip, boolean online, Consumer<Player> action) {
        if (online) {
            return button(label, tooltip, action);
        }
        return ActionButton.create(Messages.susDialogButtonOffline(label),
                Messages.susDialogTooltip("This player is offline."), BUTTON_WIDTH, null);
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
}
