package me.sbpro.cyberstaff.sus;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import me.sbpro.cyberstaff.CyberStaff;
import me.sbpro.cyberstaff.Messages;
import me.sbpro.cyberstaff.reason.PunishmentReason;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import net.wesjd.anvilgui.AnvilGUI;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/**
 * Everything you can open from a SUS player's head:
 *
 *   Head click -> player dialog
 *     [View Inventory]   [View Ender Chest]
 *     [Spectate]         [Add SUS Reason]
 *     [Change Confidence][Remove SUS Reason]
 *     [Back]
 *
 *   Add SUS Reason    -> reason menu (listed reasons + Other anvil) -> confidence hopper
 *   Change Confidence -> your notes -> confidence hopper
 *   Remove SUS Reason -> all notes  -> confirm menu
 */
public final class SusMenus {

    private static final Pattern COLOUR_CODES =
            Pattern.compile("(?i)[&\\u00a7](?:x(?:[&\\u00a7][0-9a-f]){6}|[0-9a-fk-or])");

    public static final String PERMISSION_CLEAR_REPORTS = "cyber.staff.reports.clear";

    private static final int MAX_REASON_LENGTH = 255;
    private static final int BUTTON_WIDTH = 150;

    private static final Material[] CONFIDENCE_PANES = {
            Material.RED_STAINED_GLASS_PANE,
            Material.ORANGE_STAINED_GLASS_PANE,
            Material.YELLOW_STAINED_GLASS_PANE,
            Material.LIME_STAINED_GLASS_PANE,
            Material.GREEN_STAINED_GLASS_PANE
    };

    private final CyberStaff plugin;
    private final SusManager manager;

    public SusMenus(CyberStaff plugin, SusManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    /** Latest cached data, or an empty entry for a player with no notes yet. */
    private SusPlayer current(SusPlayer player) {
        SusPlayer cached = manager.getPlayer(player.uuid());
        return cached != null ? cached : new SusPlayer(player.uuid(), player.name(), List.of());
    }

    // ================================================================
    //                         PLAYER DIALOG
    // ================================================================

    public void openPlayerDialog(Player viewer, SusPlayer target) {
        viewer.closeInventory();
        // Next tick: opening a dialog in the same tick as closing an inventory can be dropped.
        Bukkit.getScheduler().runTask(plugin, () -> viewer.showDialog(playerDialog(current(target))));
    }

    private Dialog playerDialog(SusPlayer target) {

        boolean online = Bukkit.getPlayer(target.uuid()) != null;
        List<ActionButton> buttons = new ArrayList<>();

        // Row 1
        buttons.add(onlineButton("View Inventory", "Open their inventory (/invsee).", online,
                viewer -> {
                    viewer.closeDialog();
                    viewer.performCommand("invsee " + target.name());
                }));

        buttons.add(onlineButton("View Ender Chest", "Open their ender chest.", online,
                viewer -> {
                    viewer.closeDialog();
                    viewer.performCommand("enderchest " + target.name());
                }));

        // Row 2
        buttons.add(onlineButton("Spectate", "Spectate this player (/spectate).", online,
                viewer -> {
                    viewer.closeDialog();
                    viewer.performCommand("spectate " + target.name());
                }));

        buttons.add(button("Add SUS Reason", "Add a reason and how sure you are.",
                viewer -> {
                    if (!viewer.hasPermission("cyber.staff.sus.add")) {
                        viewer.sendMessage(Messages.NO_PERMISSION);
                        return;
                    }
                    openAddReasonMenu(viewer, target);
                }));

        // Row 3
        buttons.add(button("Change Confidence", "Change how sure you are about your reasons.",
                viewer -> {
                    if (!viewer.hasPermission("cyber.staff.sus.add")) {
                        viewer.sendMessage(Messages.NO_PERMISSION);
                        return;
                    }
                    openNoteMenu(viewer, target, SusNoteMenuHolder.Mode.CONFIDENCE);
                }));

        buttons.add(button("Remove SUS Reason", "Remove one of this player's SUS reasons.",
                viewer -> {
                    if (!viewer.hasPermission("cyber.staff.sus.remove")) {
                        viewer.sendMessage(Messages.NO_PERMISSION);
                        return;
                    }
                    openNoteMenu(viewer, target, SusNoteMenuHolder.Mode.REMOVE);
                }));

        // Row 4 (only when they have reports)
        int reportCount = plugin.getReportManager().reportsFor(target.uuid()).size();
        if (reportCount > 0) {
            buttons.add(button("Clear Reports", "Remove all " + reportCount + " player reports on them.",
                    viewer -> {
                        if (!viewer.hasPermission(PERMISSION_CLEAR_REPORTS)) {
                            viewer.sendMessage(Messages.NO_PERMISSION);
                            return;
                        }
                        viewer.showDialog(clearReportsConfirm(target, reportCount));
                    }));
        }

        ActionButton back = ActionButton.create(
                Messages.SUS_DIALOG_BACK,
                null,
                BUTTON_WIDTH,
                click(viewer -> {
                    viewer.closeDialog();
                    SusMenu.open(viewer, manager, 0);
                })
        );

        DialogBase base = DialogBase.builder(Messages.susDialogTitle(target.name()))
                .canCloseWithEscape(true)
                .pause(false)
                .afterAction(DialogBase.DialogAfterAction.NONE)
                .body(List.of(DialogBody.plainMessage(
                        Messages.susDialogBody(target.notes())
                                .append(Messages.susDialogReports(
                                        plugin.getReportManager().countsFor(target.uuid()))),
                        320)))
                .build();

        return Dialog.create(factory -> factory.empty()
                .base(base)
                .type(DialogType.multiAction(buttons, back, 2)));
    }

    /** Yes / No before clearing every report on a player. */
    private Dialog clearReportsConfirm(SusPlayer target, int reportCount) {

        ActionButton yes = ActionButton.create(
                Messages.CLEAR_REPORTS_YES,
                null,
                BUTTON_WIDTH,
                click(viewer -> plugin.getReportManager().clear(target.uuid())
                        .whenComplete((removed, throwable) -> Bukkit.getScheduler().runTask(plugin, () -> {
                            if (throwable != null) {
                                databaseError(viewer, "clear reports for " + target.name(), throwable);
                                return;
                            }
                            viewer.sendMessage(Messages.reportsCleared(target.name(), removed));

                            // Still SUS (staff notes) -> back to them, otherwise back to the list.
                            if (manager.getPlayer(target.uuid()) != null) {
                                viewer.showDialog(playerDialog(current(target)));
                            } else {
                                viewer.closeDialog();
                                SusMenu.open(viewer, manager, 0);
                            }
                        })))
        );

        ActionButton no = ActionButton.create(
                Messages.CLEAR_REPORTS_NO,
                null,
                BUTTON_WIDTH,
                click(viewer -> viewer.showDialog(playerDialog(current(target))))
        );

        DialogBase base = DialogBase.builder(Messages.CLEAR_REPORTS_TITLE)
                .canCloseWithEscape(true)
                .pause(false)
                .afterAction(DialogBase.DialogAfterAction.NONE)
                .body(List.of(DialogBody.plainMessage(Messages.clearReportsBody(target.name(), reportCount), 300)))
                .build();

        return Dialog.create(factory -> factory.empty()
                .base(base)
                .type(DialogType.confirmation(yes, no)));
    }

    private ActionButton button(String label, String tooltip, Consumer<Player> action) {
        return ActionButton.create(
                Messages.susDialogButton(label),
                Messages.susDialogTooltip(tooltip),
                BUTTON_WIDTH,
                click(action)
        );
    }

    /** Greyed out with no action while the target is offline. */
    private ActionButton onlineButton(String label, String tooltip, boolean online, Consumer<Player> action) {
        if (online) {
            return button(label, tooltip, action);
        }
        return ActionButton.create(
                Messages.susDialogButtonOffline(label),
                Messages.susDialogTooltip("This player is offline."),
                BUTTON_WIDTH,
                null
        );
    }

    private static DialogAction click(Consumer<Player> action) {
        return DialogAction.customClick(
                (response, audience) -> {
                    if (audience instanceof Player player) {
                        action.accept(player);
                    }
                },
                ClickCallback.Options.builder()
                        .uses(ClickCallback.UNLIMITED_USES)
                        .build()
        );
    }

    // ================================================================
    //                    ADD NOTE: PICK A PLAYER
    // ================================================================

    /** Online players (that the viewer can see) as heads, then -> reasons -> confidence. */
    public void openPlayerPicker(Player viewer, int requestedPage) {

        List<SusPlayer> players = Bukkit.getOnlinePlayers().stream()
                .filter(online -> !online.equals(viewer) && viewer.canSee(online))
                .sorted(Comparator.comparing(Player::getName, String.CASE_INSENSITIVE_ORDER))
                .map(online -> current(new SusPlayer(online.getUniqueId(), online.getName(), List.of())))
                .toList();

        int lastPage = Math.max(0, (players.size() - 1) / SusPlayerPickerHolder.PER_PAGE);
        int page = Math.max(0, Math.min(requestedPage, lastPage));

        SusPlayerPickerHolder holder = new SusPlayerPickerHolder(page, players);
        Inventory inventory = Bukkit.createInventory(holder, 54, Messages.susPickPlayerTitle(page + 1));

        for (int slot = 0; slot < SusPlayerPickerHolder.PER_PAGE; slot++) {
            SusPlayer target = holder.playerAt(slot);
            if (target == null) {
                break;
            }

            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            org.bukkit.inventory.meta.SkullMeta meta = (org.bukkit.inventory.meta.SkullMeta) head.getItemMeta();
            meta.setOwningPlayer(Bukkit.getOfflinePlayer(target.uuid()));
            meta.displayName(Messages.susPlayerName(target.name()));

            List<Component> lore = new ArrayList<>();
            if (!target.notes().isEmpty()) {
                lore.add(Messages.susPickerExistingNotes(target.notes().size()));
                lore.add(Component.empty());
            }
            lore.add(Messages.SUS_PICK_PLAYER_LORE);
            meta.lore(lore);

            head.setItemMeta(meta);
            inventory.setItem(slot, head);
        }

        if (page > 0) {
            inventory.setItem(SusPlayerPickerHolder.SLOT_PREVIOUS, simpleItem(Material.ARROW, Messages.SUS_PREVIOUS_PAGE));
        }
        inventory.setItem(SusPlayerPickerHolder.SLOT_BACK, simpleItem(Material.BARRIER, Messages.SUS_BACK));
        if (page < lastPage) {
            inventory.setItem(SusPlayerPickerHolder.SLOT_NEXT, simpleItem(Material.ARROW, Messages.SUS_NEXT_PAGE));
        }

        viewer.openInventory(inventory);
    }

    // ================================================================
    //                        ADD REASON MENU
    // ================================================================

    public void openAddReasonMenu(Player viewer, SusPlayer target) {

        SusPlayer susPlayer = current(target);

        List<PunishmentReason> reasons = new ArrayList<>(plugin.getReasonManager().all());
        reasons.sort(Comparator.comparing(PunishmentReason::displayName, String.CASE_INSENSITIVE_ORDER));

        Map<Integer, String> slots = new HashMap<>();
        List<ItemStack> items = new ArrayList<>();

        for (PunishmentReason reason : reasons) {
            if (items.size() >= 45) {
                break;
            }
            slots.put(items.size(), reason.displayName());
            items.add(reasonItem(viewer, susPlayer, reason.displayName()));
        }

        SusReasonMenuHolder holder = new SusReasonMenuHolder(susPlayer, slots);
        Inventory inventory = Bukkit.createInventory(holder, 54, Messages.addSusReasonTitle(susPlayer.name()));

        for (int slot = 0; slot < items.size(); slot++) {
            inventory.setItem(slot, items.get(slot));
        }

        inventory.setItem(SusReasonMenuHolder.SLOT_BACK, simpleItem(Material.BARRIER, Messages.SUS_BACK));
        inventory.setItem(SusReasonMenuHolder.SLOT_OTHER,
                simpleItem(Material.ANVIL, Messages.SUS_OTHER_ITEM, List.of(Messages.SUS_OTHER_LORE)));

        viewer.openInventory(inventory);
    }

    private ItemStack reasonItem(Player viewer, SusPlayer susPlayer, String reason) {

        SusNote own = manager.findOwnNote(susPlayer.uuid(), viewer.getUniqueId(), reason);

        long others = susPlayer.notes().stream()
                .filter(note -> !note.staffUuid().equals(viewer.getUniqueId()))
                .filter(note -> note.reason().equalsIgnoreCase(reason))
                .count();

        List<Component> lore = new ArrayList<>();

        if (own != null) {
            lore.add(Messages.susReasonAddedByYou(own.confidence()));
        }
        if (others > 0) {
            lore.add(Messages.susReasonOtherStaff((int) others));
        }
        if (!lore.isEmpty()) {
            lore.add(Component.empty());
        }
        lore.add(own != null ? Messages.CLICK_TO_CHANGE_CONFIDENCE : Messages.CLICK_TO_ADD_REASON);

        ItemStack item = simpleItem(own != null ? Material.KNOWLEDGE_BOOK : Material.BOOK,
                Messages.susReasonOption(reason), lore);

        if (own != null) {
            ItemMeta meta = item.getItemMeta();
            meta.setEnchantmentGlintOverride(true);
            item.setItemMeta(meta);
        }

        return item;
    }

    /** A listed or custom reason was picked: choose a confidence (or change it if you already added it). */
    public void pickReason(Player viewer, SusPlayer target, String reason) {
        SusNote own = manager.findOwnNote(target.uuid(), viewer.getUniqueId(), reason);
        openConfidenceMenu(viewer, target, own != null ? own.reason() : reason, own);
    }

    /** "Other": type a custom reason in an anvil, then pick a confidence. */
    public void openCustomReason(Player viewer, SusPlayer target) {

        new AnvilGUI.Builder()
                .plugin(plugin)
                .jsonTitle(GsonComponentSerializer.gson().serialize(Messages.SUS_CUSTOM_TITLE))
                .itemLeft(new ItemStack(Material.PAPER))
                .text("Reason")
                .onClick((slot, snapshot) -> {

                    if (slot != AnvilGUI.Slot.OUTPUT) {
                        return Collections.emptyList();
                    }

                    String reason = COLOUR_CODES.matcher(snapshot.getText()).replaceAll("").trim();

                    if (reason.isBlank()) {
                        return List.of(AnvilGUI.ResponseAction.replaceInputText("Reason"));
                    }

                    if (reason.length() > MAX_REASON_LENGTH) {
                        return List.of(AnvilGUI.ResponseAction.replaceInputText(
                                reason.substring(0, MAX_REASON_LENGTH)));
                    }

                    return List.of(
                            AnvilGUI.ResponseAction.close(),
                            AnvilGUI.ResponseAction.run(() -> pickReason(viewer, target, reason))
                    );
                })
                .open(viewer);
    }

    // ================================================================
    //                       CONFIDENCE HOPPER
    // ================================================================

    public void openConfidenceMenu(Player viewer, SusPlayer target, String reason, SusNote existing) {

        SusConfidenceHolder holder = new SusConfidenceHolder(current(target), reason, existing);
        Inventory inventory = Bukkit.createInventory(holder, InventoryType.HOPPER, Messages.susConfidenceTitle(reason));

        for (int confidence = SusNote.MIN_CONFIDENCE; confidence <= SusNote.MAX_CONFIDENCE; confidence++) {

            boolean currentLevel = existing != null && existing.confidence() == confidence;

            List<Component> lore = new ArrayList<>();
            if (currentLevel) {
                lore.add(Messages.CONFIDENCE_LORE_CURRENT);
            }
            lore.add(Messages.CONFIDENCE_LORE_PICK);

            ItemStack pane = simpleItem(CONFIDENCE_PANES[confidence - 1], Messages.confidencePaneName(confidence), lore);

            if (currentLevel) {
                ItemMeta meta = pane.getItemMeta();
                meta.setEnchantmentGlintOverride(true);
                pane.setItemMeta(meta);
            }

            inventory.setItem(confidence - 1, pane);
        }

        viewer.openInventory(inventory);
    }

    /** A pane in the hopper was clicked (slot 0-4 = confidence 1-5). */
    public void applyConfidence(Player viewer, SusConfidenceHolder holder, int confidence) {

        SusPlayer target = holder.player();
        viewer.closeInventory();

        if (holder.existing() != null) {

            SusNote note = holder.existing();

            manager.updateConfidence(target.uuid(), note.susId(), confidence)
                    .whenComplete((updated, throwable) -> Bukkit.getScheduler().runTask(plugin, () -> {
                        if (throwable != null) {
                            databaseError(viewer, "change SUS confidence for " + target.name(), throwable);
                            return;
                        }
                        viewer.sendMessage(Messages.susConfidenceUpdated(target.name(), note.reason(), confidence));
                        openPlayerDialog(viewer, target);
                    }));
            return;
        }

        manager.addNote(target.uuid(), target.name(), holder.reason(), confidence,
                        viewer.getUniqueId(), viewer.getName())
                .whenComplete((result, throwable) -> Bukkit.getScheduler().runTask(plugin, () -> {
                    if (throwable != null) {
                        databaseError(viewer, "add SUS reason for " + target.name(), throwable);
                        return;
                    }
                    if (result.status() == SusManager.AddResult.Status.ALREADY_EXISTS) {
                        viewer.sendMessage(Messages.susAlreadyAddedByYou(target.name(), holder.reason()));
                        return;
                    }
                    viewer.sendMessage(Messages.susAddedWithConfidence(result.note()));
                    openPlayerDialog(viewer, target);
                }));
    }

    // ================================================================
    //                 NOTE MENU (remove / change confidence)
    // ================================================================

    public void openNoteMenu(Player viewer, SusPlayer target, SusNoteMenuHolder.Mode mode) {

        SusPlayer susPlayer = current(target);

        List<SusNote> notes = mode == SusNoteMenuHolder.Mode.CONFIDENCE
                ? susPlayer.notes().stream().filter(note -> note.staffUuid().equals(viewer.getUniqueId())).toList()
                : susPlayer.notes();

        if (notes.isEmpty()) {
            viewer.sendMessage(mode == SusNoteMenuHolder.Mode.CONFIDENCE ? Messages.SUS_NO_OWN_NOTES : Messages.SUS_NO_NOTES);
            return;
        }

        SusNoteMenuHolder holder = new SusNoteMenuHolder(susPlayer, mode, notes);
        Inventory inventory = Bukkit.createInventory(holder, 54,
                mode == SusNoteMenuHolder.Mode.CONFIDENCE
                        ? Messages.changeConfidenceTitle(susPlayer.name())
                        : Messages.deleteSusReasonTitle(susPlayer.name()));

        for (int slot = 0; slot < notes.size() && slot < 45; slot++) {
            SusNote note = notes.get(slot);
            inventory.setItem(slot, simpleItem(Material.PAPER, Messages.susNoteOption(note.reason()), List.of(
                    Messages.noteLoreConfidence(note.confidence()),
                    Messages.noteLoreAddedBy(note.staffName()),
                    Component.empty(),
                    mode == SusNoteMenuHolder.Mode.CONFIDENCE
                            ? Messages.CLICK_TO_CHANGE_CONFIDENCE
                            : Messages.CLICK_TO_REMOVE_REASON
            )));
        }

        inventory.setItem(SusNoteMenuHolder.SLOT_BACK, simpleItem(Material.BARRIER, Messages.SUS_BACK));

        viewer.openInventory(inventory);
    }

    // ================================================================
    //                        REMOVE CONFIRM
    // ================================================================

    public void openRemoveConfirm(Player viewer, SusPlayer target, SusNote note) {

        Inventory inventory = Bukkit.createInventory(new SusConfirmHolder(target, note), 27, Messages.CONFIRM_DELETE_TITLE);

        inventory.setItem(10, simpleItem(Material.RED_STAINED_GLASS_PANE, Messages.SUS_CANCEL));
        inventory.setItem(13, simpleItem(Material.PAPER, Messages.DELETE_SUS_REASON_ITEM, List.of(
                Messages.deleteLorePlayer(target.name()),
                Messages.deleteLoreReason(note.reason()),
                Messages.noteLoreConfidence(note.confidence()),
                Messages.noteLoreAddedBy(note.staffName()),
                Component.empty(),
                Messages.CANNOT_BE_UNDONE
        )));
        inventory.setItem(16, simpleItem(Material.GREEN_STAINED_GLASS_PANE, Messages.SUS_CONFIRM));

        viewer.openInventory(inventory);
    }

    public void removeConfirmed(Player viewer, SusConfirmHolder holder) {

        SusPlayer target = holder.player();
        SusNote note = holder.note();
        viewer.closeInventory();

        manager.removeNoteById(target.uuid(), note.susId())
                .whenComplete((removed, throwable) -> Bukkit.getScheduler().runTask(plugin, () -> {
                    if (throwable != null) {
                        databaseError(viewer, "remove SUS reason for " + target.name(), throwable);
                        return;
                    }
                    if (!removed) {
                        viewer.sendMessage(Messages.susReasonNotFound(target.name(), note.reason()));
                        return;
                    }
                    viewer.sendMessage(Messages.susRemoved(note));

                    // Back to the player if they still have notes, otherwise to the list.
                    if (manager.getPlayer(target.uuid()) != null) {
                        openPlayerDialog(viewer, target);
                    } else {
                        SusMenu.open(viewer, manager, 0);
                    }
                }));
    }

    // ================================================================
    //                            HELPERS
    // ================================================================

    private void databaseError(Player viewer, String action, Throwable throwable) {
        Throwable cause = throwable;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        plugin.getLogger().warning("Failed to " + action + ": "
                + (cause.getMessage() != null ? cause.getMessage() : cause.getClass().getSimpleName()));
        viewer.sendMessage(Messages.DATABASE_ERROR);
    }

    private static ItemStack simpleItem(Material material, Component name) {
        return simpleItem(material, name, List.of());
    }

    private static ItemStack simpleItem(Material material, Component name, List<Component> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(name);
            if (!lore.isEmpty()) {
                meta.lore(lore);
            }
            item.setItemMeta(meta);
        }
        return item;
    }
}
