package me.sbpro.cyberstaff.report;

import me.sbpro.cyberstaff.CyberStaff;
import me.sbpro.cyberstaff.Messages;
import me.sbpro.cyberstaff.reason.PunishmentReason;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import net.wesjd.anvilgui.AnvilGUI;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.time.Duration;
import java.util.*;
import java.util.regex.Pattern;

/**
 * /report <player>:
 *   hopper [Hacking] [XRay] [Autoclicking] [Macros] [All Reasons]
 *   All Reasons -> every reason in punishments.yml + Other (type your own)
 *
 * /reports (staff): every reported player, with who reported them.
 */
public final class ReportMenus {

    /** The 4 quick reasons, and the item shown for each (names match punishments.yml). */
    private static final LinkedHashMap<String, Material> QUICK_REASONS = new LinkedHashMap<>();

    static {
        QUICK_REASONS.put("Hacking", Material.DIAMOND_SWORD);
        QUICK_REASONS.put("XRay", Material.DIAMOND_ORE);
        QUICK_REASONS.put("Autoclicking", Material.STONE_BUTTON);
        QUICK_REASONS.put("Macros", Material.REPEATER);
    }

    private static final Pattern COLOUR_CODES =
            Pattern.compile("(?i)[&\\u00a7](?:x(?:[&\\u00a7][0-9a-f]){6}|[0-9a-fk-or])");

    private static final int MAX_REASON_LENGTH = 255;
    private static final int LORE_REPORTS_SHOWN = 10;

    private final CyberStaff plugin;
    private final ReportManager manager;

    public ReportMenus(CyberStaff plugin, ReportManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    // ================================================================
    //                        /report HOPPER
    // ================================================================

    public void openQuick(Player reporter, UUID targetUuid, String targetName) {

        Map<Integer, String> slots = new HashMap<>();
        int index = 0;
        for (String reason : QUICK_REASONS.keySet()) {
            slots.put(index++, reason);
        }

        ReportMenuHolder holder = ReportMenuHolder.reasons(ReportMenuHolder.Type.QUICK, targetUuid, targetName, slots);
        Inventory inventory = Bukkit.createInventory(holder, InventoryType.HOPPER, Messages.reportTitle(targetName));

        slots.forEach((slot, reason) -> inventory.setItem(slot, item(QUICK_REASONS.get(reason),
                Messages.reportReasonName(reason), List.of(Messages.REPORT_CLICK_TO_REPORT))));

        inventory.setItem(ReportMenuHolder.SLOT_ALL_REASONS, item(Material.BOOK, Messages.REPORT_ALL_REASONS,
                List.of(Messages.REPORT_ALL_REASONS_LORE)));

        reporter.openInventory(inventory);
    }

    // ================================================================
    //                       FULL REASON LIST
    // ================================================================

    public void openReasons(Player reporter, UUID targetUuid, String targetName) {

        List<PunishmentReason> reasons = new ArrayList<>(plugin.getReasonManager().all());
        reasons.sort(Comparator.comparing(PunishmentReason::displayName, String.CASE_INSENSITIVE_ORDER));

        Map<Integer, String> slots = new HashMap<>();
        for (int slot = 0; slot < reasons.size() && slot < 45; slot++) {
            slots.put(slot, reasons.get(slot).displayName());
        }

        ReportMenuHolder holder = ReportMenuHolder.reasons(ReportMenuHolder.Type.REASONS, targetUuid, targetName, slots);
        Inventory inventory = Bukkit.createInventory(holder, 54, Messages.reportTitle(targetName));

        slots.forEach((slot, reason) -> inventory.setItem(slot,
                item(Material.PAPER, Messages.reportReasonName(reason), List.of(Messages.REPORT_CLICK_TO_REPORT))));

        inventory.setItem(ReportMenuHolder.SLOT_BACK, item(Material.BARRIER, Messages.SUS_BACK, List.of()));
        inventory.setItem(ReportMenuHolder.SLOT_OTHER, item(Material.ANVIL, Messages.SUS_OTHER_ITEM,
                List.of(Messages.REPORT_OTHER_LORE)));

        reporter.openInventory(inventory);
    }

    /** "Other": type your own reason in an anvil. */
    public void openCustom(Player reporter, UUID targetUuid, String targetName) {

        java.util.concurrent.atomic.AtomicBoolean done = new java.util.concurrent.atomic.AtomicBoolean();
        new AnvilGUI.Builder()
                .plugin(plugin)
                .jsonTitle(GsonComponentSerializer.gson().serialize(Messages.REPORT_CUSTOM_TITLE))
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
                        return List.of(AnvilGUI.ResponseAction.replaceInputText(reason.substring(0, MAX_REASON_LENGTH)));
                    }

                    return List.of(
                            AnvilGUI.ResponseAction.close(),
                            AnvilGUI.ResponseAction.run(() -> {
                                done.set(true);
                                submit(reporter, targetUuid, targetName, reason);
                            })
                    );
                })
                .onClose(state -> {
                    if (!done.get()) {
                        org.bukkit.Bukkit.getScheduler().runTask(plugin, () -> openReasons(reporter, targetUuid, targetName));
                    }
                })
                .open(reporter);
    }

    // ================================================================
    //                            SUBMIT
    // ================================================================

    public void submit(Player reporter, UUID targetUuid, String targetName, String reason) {

        reporter.closeInventory();

        Duration left = manager.cooldownLeft(reporter.getUniqueId(), targetUuid, reason);
        if (!left.isZero()) {
            reporter.sendMessage(Messages.reportCooldown(targetName, reason, left));
            return;
        }

        manager.add(targetUuid, targetName, reason, reporter.getUniqueId(), reporter.getName())
                .whenComplete((report, throwable) -> Bukkit.getScheduler().runTask(plugin, () -> {
                    if (throwable != null) {
                        Throwable cause = throwable;
                        while (cause.getCause() != null) {
                            cause = cause.getCause();
                        }
                        plugin.getLogger().warning("Failed to save report on " + targetName + ": " + cause.getMessage());
                        reporter.sendMessage(Messages.DATABASE_ERROR);
                        return;
                    }
                    reporter.sendMessage(Messages.reportSent(targetName, reason));
                }));
    }

    // ================================================================
    //                       STAFF /reports LIST
    // ================================================================

    public void openList(Player viewer, int requestedPage) {

        Map<UUID, String> reported = manager.reportedPlayers();

        // Most recently reported first.
        List<UUID> players = reported.keySet().stream()
                .sorted(Comparator.comparing((UUID uuid) -> latest(uuid).createdAt()).reversed())
                .toList();

        int lastPage = Math.max(0, (players.size() - 1) / ReportMenuHolder.PER_PAGE);
        int page = Math.max(0, Math.min(requestedPage, lastPage));

        ReportMenuHolder holder = ReportMenuHolder.list(page, players);
        Inventory inventory = Bukkit.createInventory(holder, 54, Messages.reportsListTitle(page + 1));

        for (int slot = 0; slot < ReportMenuHolder.PER_PAGE; slot++) {
            UUID uuid = holder.playerAt(slot);
            if (uuid == null) {
                break;
            }

            List<Report> reports = manager.reportsFor(uuid);

            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) head.getItemMeta();
            meta.setOwningPlayer(Bukkit.getOfflinePlayer(uuid));
            meta.displayName(Messages.susPlayerName(reported.get(uuid)));

            List<Component> lore = new ArrayList<>();
            lore.add(Messages.reportsTotal(reports.size()));
            lore.add(Component.empty());

            // Newest first: "Hacking - by Steve (5m ago)"
            List<Report> newest = new ArrayList<>(reports);
            Collections.reverse(newest);
            newest.stream().limit(LORE_REPORTS_SHOWN).forEach(report -> lore.add(Messages.reportLoreLine(report)));
            if (newest.size() > LORE_REPORTS_SHOWN) {
                lore.add(Messages.reportsMore(newest.size() - LORE_REPORTS_SHOWN));
            }

            lore.add(Component.empty());
            lore.add(Messages.SUS_LORE_MANAGE);
            meta.lore(lore);

            head.setItemMeta(meta);
            inventory.setItem(slot, head);
        }

        if (page > 0) {
            inventory.setItem(ReportMenuHolder.SLOT_PREVIOUS, item(Material.ARROW, Messages.SUS_PREVIOUS_PAGE, List.of()));
        }
        inventory.setItem(49, item(Material.BOOK, Messages.susPage(page + 1, lastPage + 1), List.of()));
        if (page < lastPage) {
            inventory.setItem(ReportMenuHolder.SLOT_NEXT, item(Material.ARROW, Messages.SUS_NEXT_PAGE, List.of()));
        }

        viewer.openInventory(inventory);
    }

    public String nameOf(UUID uuid) {
        return manager.reportedPlayers().getOrDefault(uuid, "Unknown");
    }

    private Report latest(UUID uuid) {
        List<Report> reports = manager.reportsFor(uuid);
        return reports.get(reports.size() - 1);
    }

    // ================================================================
    //                            HELPERS
    // ================================================================

    private static ItemStack item(Material material, Component name, List<Component> lore) {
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
