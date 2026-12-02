package me.sbpro.cyberstaff.offend.menu;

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
import me.sbpro.cyberstaff.offend.PunishmentIssuer;
import me.sbpro.cyberstaff.punishment.Punishment;
import me.sbpro.cyberstaff.punishment.PunishmentManager;
import me.sbpro.cyberstaff.punishment.PunishmentTier;
import me.sbpro.cyberstaff.reason.PunishmentReason;
import me.sbpro.cyberstaff.reason.ReasonManager;
import me.sbpro.cyberstaff.util.PlayerLookup;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import net.wesjd.anvilgui.AnvilGUI;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.*;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/**
 * The /offend menu:
 *
 *   /offend          -> pick a player (online heads, or anvil for an offline name)
 *   /offend Steve    -> pick a reason (listed reasons, or anvil for a custom one -> pick its tier)
 *   then             -> confirm dialog showing the exact punishment
 *
 * Typing the full command (/offend Steve Hacking) still punishes straight away.
 */
public final class OffendMenus {

    private static final Pattern COLOUR_CODES =
            Pattern.compile("(?i)[&\\u00a7](?:x(?:[&\\u00a7][0-9a-f]){6}|[0-9a-fk-or])");

    private static final int BUTTON_WIDTH = 150;

    private final CyberStaff plugin;

    public OffendMenus(CyberStaff plugin) {
        this.plugin = plugin;
    }

    // ================================================================
    //                          PICK A PLAYER
    // ================================================================

    public void openPlayers(Player viewer, int requestedPage) {
        List<Player> online = Bukkit.getOnlinePlayers().stream()
                .filter(player -> !player.equals(viewer) && viewer.canSee(player))
                .sorted(Comparator.comparing(Player::getName, String.CASE_INSENSITIVE_ORDER))
                .map(player -> (Player) player)
                .toList();

        List<String> entries = online.stream().map(player -> player.getUniqueId().toString()).toList();
        OffendMenuHolder probe = new OffendMenuHolder(OffendMenuHolder.Type.PLAYERS, 0, entries, null, null, null);
        int page = Math.max(0, Math.min(requestedPage, probe.lastPage()));

        OffendMenuHolder holder = new OffendMenuHolder(OffendMenuHolder.Type.PLAYERS, page, entries, null, null, null);
        Inventory inventory = Bukkit.createInventory(holder, 54, Messages.offendPlayersTitle(page + 1));
        holder.setInventory(inventory);

        for (int slot = 0; slot < OffendMenuHolder.PER_PAGE; slot++) {
            String entry = holder.entryAt(slot);
            if (entry == null) {
                break;
            }
            Player target = Bukkit.getPlayer(UUID.fromString(entry));
            if (target != null) {
                inventory.setItem(slot, head(target));
            }
        }

        pageButtons(inventory, holder);
        inventory.setItem(OffendMenuHolder.SLOT_ANVIL, item(Material.ANVIL, Messages.OFFEND_OFFLINE_PLAYER_ITEM,
                List.of(Messages.OFFEND_OFFLINE_PLAYER_LORE)));

        viewer.openInventory(inventory);
    }

    /** Anvil: type an offline player's name. */
    public void openOfflinePlayer(Player viewer) {
        java.util.concurrent.atomic.AtomicBoolean done = new java.util.concurrent.atomic.AtomicBoolean();
        new AnvilGUI.Builder()
                .plugin(plugin)
                .jsonTitle(GsonComponentSerializer.gson().serialize(Messages.OFFEND_OFFLINE_PLAYER_TITLE))
                .itemLeft(new ItemStack(Material.PLAYER_HEAD))
                .text("Name")
                .onClick((slot, snapshot) -> {
                    if (slot != AnvilGUI.Slot.OUTPUT) {
                        return Collections.emptyList();
                    }
                    String name = snapshot.getText().trim();
                    if (!name.matches("[A-Za-z0-9_]{1,16}")) {
                        return List.of(AnvilGUI.ResponseAction.replaceInputText("Name"));
                    }
                    return List.of(
                            AnvilGUI.ResponseAction.close(),
                            AnvilGUI.ResponseAction.run(() -> {
                                done.set(true);
                                openForName(viewer, name);
                            })
                    );
                })
                .onClose(state -> {
                    if (!done.get()) {
                        Bukkit.getScheduler().runTask(plugin, () -> openPlayers(viewer, 0));
                    }
                })
                .open(viewer);
    }

    /** Looks the name up (online, then the network player table) and opens its reasons. */
    public void openForName(Player viewer, String name) {
        PlayerLookup.find(plugin, name).whenComplete((result, throwable) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (!viewer.isOnline()) {
                return;
            }
            if (throwable != null) {
                viewer.sendMessage(Messages.DATABASE_ERROR);
                return;
            }
            if (!result.found()) {
                viewer.sendMessage(Messages.UNKNOWN_PLAYER);
                return;
            }
            openReasons(viewer, result.uuid(), result.name(), 0);
        }));
    }

    // ================================================================
    //                          PICK A REASON
    // ================================================================

    public void openReasons(Player viewer, UUID targetUuid, String targetName, int requestedPage) {
        openReasons(viewer, targetUuid, targetName, requestedPage, null);
    }

    /** @param back where Back/Esc goes (e.g. the player's /players dialog); null = the player picker */
    public void openReasons(Player viewer, UUID targetUuid, String targetName, int requestedPage, Runnable back) {
        List<PunishmentReason> reasons = sortedReasons();
        List<String> entries = reasons.stream().map(PunishmentReason::id).toList();

        OffendMenuHolder probe = new OffendMenuHolder(OffendMenuHolder.Type.REASONS, 0, entries, targetUuid, targetName, null);
        int page = Math.max(0, Math.min(requestedPage, probe.lastPage()));

        OffendMenuHolder holder = new OffendMenuHolder(OffendMenuHolder.Type.REASONS, page, entries, targetUuid, targetName, null).back(back);
        Inventory inventory = Bukkit.createInventory(holder, 54, Messages.offendReasonsTitle(targetName));
        holder.setInventory(inventory);

        Map<String, PunishmentReason> byId = new HashMap<>();
        reasons.forEach(reason -> byId.put(reason.id(), reason));

        for (int slot = 0; slot < OffendMenuHolder.PER_PAGE; slot++) {
            String id = holder.entryAt(slot);
            if (id == null) {
                break;
            }
            PunishmentReason reason = byId.get(id);
            inventory.setItem(slot, item(Material.PAPER, Messages.offendReasonItem(reason.displayName()),
                    List.of(Messages.offendReasonTier(plugin.getPunishmentManager().getTierDisplayName(reason.tier())),
                            Component.empty(),
                            Messages.OFFEND_CLICK_TO_PUNISH)));
        }

        pageButtons(inventory, holder);
        inventory.setItem(OffendMenuHolder.SLOT_BACK, item(Material.BARRIER, Messages.SUS_BACK, List.of()));
        inventory.setItem(OffendMenuHolder.SLOT_ANVIL, item(Material.ANVIL, Messages.OFFEND_CUSTOM_REASON_ITEM,
                List.of(Messages.OFFEND_CUSTOM_REASON_LORE)));

        viewer.openInventory(inventory);
    }

    public PunishmentReason reason(String id) {
        return plugin.getReasonManager().all().stream()
                .filter(reason -> reason.id().equals(id))
                .findFirst()
                .orElse(null);
    }

    private List<PunishmentReason> sortedReasons() {
        List<PunishmentReason> reasons = new ArrayList<>(plugin.getReasonManager().all());
        reasons.sort(Comparator.comparing(PunishmentReason::tier, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(PunishmentReason::displayName, String.CASE_INSENSITIVE_ORDER));
        return reasons;
    }

    /** Anvil: type a custom reason, then pick its tier. */
    public void openCustomReason(Player viewer, UUID targetUuid, String targetName, Runnable back) {
        java.util.concurrent.atomic.AtomicBoolean done = new java.util.concurrent.atomic.AtomicBoolean();
        new AnvilGUI.Builder()
                .plugin(plugin)
                .jsonTitle(GsonComponentSerializer.gson().serialize(Messages.OFFEND_CUSTOM_REASON_TITLE))
                .itemLeft(new ItemStack(Material.PAPER))
                .text("Reason")
                .onClick((slot, snapshot) -> {
                    if (slot != AnvilGUI.Slot.OUTPUT) {
                        return Collections.emptyList();
                    }
                    String text = COLOUR_CODES.matcher(snapshot.getText()).replaceAll("").trim();
                    if (text.isBlank() || text.equalsIgnoreCase("Reason")) {
                        return List.of(AnvilGUI.ResponseAction.replaceInputText("Reason"));
                    }
                    if (text.length() > ReasonManager.MAX_CUSTOM_LENGTH) {
                        text = text.substring(0, ReasonManager.MAX_CUSTOM_LENGTH);
                    }
                    String reason = text;
                    return List.of(
                            AnvilGUI.ResponseAction.close(),
                            AnvilGUI.ResponseAction.run(() -> {
                                done.set(true);
                                openTiers(viewer, targetUuid, targetName, reason, back);
                            })
                    );
                })
                .onClose(state -> {
                    if (!done.get()) {
                        Bukkit.getScheduler().runTask(plugin, () -> openReasons(viewer, targetUuid, targetName, 0, back));
                    }
                })
                .open(viewer);
    }

    // ================================================================
    //                    PICK A TIER (custom reason)
    // ================================================================

    public void openTiers(Player viewer, UUID targetUuid, String targetName, String customReason, Runnable back) {
        List<PunishmentTier> tiers = new ArrayList<>(plugin.getPunishmentConfig().getTiers());
        tiers.sort(Comparator.comparing(PunishmentTier::id, String.CASE_INSENSITIVE_ORDER));
        List<String> entries = tiers.stream().map(PunishmentTier::id).toList();

        OffendMenuHolder holder = new OffendMenuHolder(OffendMenuHolder.Type.TIERS, 0, entries, targetUuid, targetName, customReason).back(back);
        Inventory inventory = Bukkit.createInventory(holder, 54, Messages.offendTiersTitle(customReason));
        holder.setInventory(inventory);

        for (int slot = 0; slot < OffendMenuHolder.PER_PAGE && slot < tiers.size(); slot++) {
            PunishmentTier tier = tiers.get(slot);
            List<Component> lore = new ArrayList<>();
            new TreeMap<>(tier.offences()).forEach((number, punishment) ->
                    lore.add(Messages.offendTierLine(number, punishment.display())));
            lore.add(Component.empty());
            lore.add(Messages.OFFEND_CLICK_TO_PICK_TIER);
            inventory.setItem(slot, item(Material.BOOK, Messages.offendReasonItem(tier.displayName()), lore));
        }

        inventory.setItem(OffendMenuHolder.SLOT_BACK, item(Material.BARRIER, Messages.SUS_BACK, List.of()));
        viewer.openInventory(inventory);
    }

    // ================================================================
    //                             CONFIRM
    // ================================================================

    /** Works out the punishment this would give, then shows Confirm / Cancel. */
    public void openConfirm(Player viewer, UUID targetUuid, String targetName, PunishmentReason reason, Runnable back) {
        viewer.closeInventory();
        plugin.getPunishmentManager().preview(targetUuid, reason).whenComplete((preview, throwable) ->
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (!viewer.isOnline()) {
                        return;
                    }
                    if (throwable != null) {
                        viewer.sendMessage(Messages.DATABASE_ERROR);
                        return;
                    }
                    if (preview == null) {
                        viewer.sendMessage(Messages.INVALID_PUNISHMENT);
                        return;
                    }
                    viewer.showDialog(confirmDialog(targetUuid, targetName, reason, preview, back));
                }));
    }

    private Dialog confirmDialog(UUID targetUuid, String targetName, PunishmentReason reason,
                                 PunishmentManager.Preview preview, Runnable back) {

        Punishment punishment = preview.punishment();

        ActionButton confirm = ActionButton.create(Messages.OFFEND_CONFIRM, null, BUTTON_WIDTH, click(staff -> {
            staff.closeDialog();
            if (!plugin.getStaffModeManager().require(staff)) {
                return;
            }
            PunishmentIssuer.issue(plugin, staff, targetUuid, targetName, reason);
        }));

        ActionButton cancel = ActionButton.create(Messages.CLEAR_REPORTS_NO, null, BUTTON_WIDTH, click(staff -> {
            staff.closeDialog();
            openReasons(staff, targetUuid, targetName, 0, back);
        }));

        DialogBase base = DialogBase.builder(Messages.OFFEND_CONFIRM_TITLE)
                .canCloseWithEscape(true)
                .pause(false)
                .afterAction(DialogBase.DialogAfterAction.NONE)
                .body(List.of(DialogBody.plainMessage(Messages.offendConfirmBody(
                        targetName, reason.displayName(), preview.tier().displayName(),
                        preview.offenceNumber(), punishment.display()), 300)))
                .build();

        return Dialog.create(factory -> factory.empty()
                .base(base)
                .type(DialogType.confirmation(confirm, cancel)));
    }

    // ================================================================
    //                             HELPERS
    // ================================================================

    private static void pageButtons(Inventory inventory, OffendMenuHolder holder) {
        if (holder.page() > 0) {
            inventory.setItem(OffendMenuHolder.SLOT_PREVIOUS, item(Material.ARROW, Messages.SUS_PREVIOUS_PAGE, List.of()));
        }
        if (holder.page() < holder.lastPage()) {
            inventory.setItem(OffendMenuHolder.SLOT_NEXT, item(Material.ARROW, Messages.SUS_NEXT_PAGE, List.of()));
        }
    }

    private static ItemStack head(Player target) {
        ItemStack skull = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) skull.getItemMeta();
        meta.setOwningPlayer(target);
        meta.displayName(Messages.susPlayerName(target.getName()));
        meta.lore(List.of(Messages.OFFEND_CLICK_TO_PICK_PLAYER));
        skull.setItemMeta(meta);
        skull.setData(DataComponentTypes.TOOLTIP_DISPLAY, TooltipDisplay.tooltipDisplay()
                .addHiddenComponents(DataComponentTypes.PROFILE)
                .build());
        return skull;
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
}
