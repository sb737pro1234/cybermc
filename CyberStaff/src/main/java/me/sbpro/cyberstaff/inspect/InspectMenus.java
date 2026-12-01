package me.sbpro.cyberstaff.inspect;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import me.sbpro.cyberstaff.CyberStaff;
import me.sbpro.cyberstaff.Messages;
import me.sbpro.cyberstaff.freeze.FreezeManager;
import me.sbpro.cyberstaff.report.Report;
import me.sbpro.cyberstaff.sus.SusPlayer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * /inspect <player> dialog (looks like the /sus player dialog):
 *
 *     [View Inventory]    [View Ender Chest]
 *     [Spectate]          [Freeze / Unfreeze]
 *     [View SUS Reasons]  [View Reports]
 *     [Close]
 *
 * Inventory, ender chest, spectate and freeze are greyed out while the player is offline.
 */
public final class InspectMenus {

    private static final int BUTTON_WIDTH = 150;
    private static final int BODY_WIDTH = 320;
    private static final int MAX_REPORT_LINES = 15;

    private final CyberStaff plugin;
    private final FreezeManager freeze;

    public InspectMenus(CyberStaff plugin, FreezeManager freeze) {
        this.plugin = plugin;
        this.freeze = freeze;
    }

    public void open(Player viewer, UUID target, String name) {
        viewer.showDialog(main(viewer, target, name));
    }

    // ================================================================
    //                              MAIN
    // ================================================================

    private Dialog main(Player viewer, UUID targetUuid, String name) {

        Player online = Bukkit.getPlayer(targetUuid);
        if (online != null && !viewer.canSee(online)) {
            online = null;
        }
        boolean isOnline = online != null;
        boolean frozen = isOnline && freeze.isFrozen(online);
        String targetName = isOnline ? online.getName() : name;

        SusPlayer sus = susPlayer(targetUuid, targetName);
        int reportCount = plugin.getReportManager().reportsFor(targetUuid).size();

        List<ActionButton> buttons = new ArrayList<>();

        // Row 1
        buttons.add(onlineButton("View Inventory", "Open their inventory (/invsee).", isOnline,
                staff -> {
                    staff.closeDialog();
                    staff.performCommand("invsee " + targetName);
                }));

        buttons.add(onlineButton("View Ender Chest", "Open their ender chest.", isOnline,
                staff -> {
                    staff.closeDialog();
                    staff.performCommand("enderchest " + targetName);
                }));

        // Row 2
        buttons.add(onlineButton("Spectate", "Spectate this player (/spectate).", isOnline,
                staff -> {
                    staff.closeDialog();
                    staff.performCommand("spectate " + targetName);
                }));

        buttons.add(onlineButton(frozen ? "Unfreeze" : "Freeze",
                frozen ? "Let them move and act again." : "Stop them moving and doing anything except chat.",
                isOnline,
                staff -> {
                    staff.performCommand("freeze " + targetName);
                    staff.showDialog(main(staff, targetUuid, targetName));
                }));

        // Row 3
        buttons.add(button("View SUS Reasons", "See this player's SUS reasons.",
                staff -> staff.showDialog(susReasons(targetUuid, targetName))));

        buttons.add(button("View Reports", "See who reported this player and why.",
                staff -> staff.showDialog(reports(targetUuid, targetName))));

        ActionButton close = ActionButton.create(Messages.GUIDE_CLOSE, null, BUTTON_WIDTH, click(Player::closeDialog));

        return dialog(
                Messages.inspectTitle(targetName),
                Messages.inspectBody(isOnline, frozen, sus.notes().size(), reportCount),
                buttons,
                close
        );
    }

    // ================================================================
    //                           SUS REASONS
    // ================================================================

    private Dialog susReasons(UUID targetUuid, String name) {

        SusPlayer sus = susPlayer(targetUuid, name);

        List<ActionButton> buttons = List.of(
                button("Manage SUS", "Add, change or remove SUS reasons.",
                        staff -> {
                            staff.closeDialog();
                            plugin.getSusMenus().openPlayerDialog(staff, sus);
                        })
        );

        return dialog(Messages.inspectSubTitle(name, "SUS Reasons"),
                Messages.susDialogBody(sus.notes()), buttons, back(targetUuid, name));
    }

    // ================================================================
    //                             REPORTS
    // ================================================================

    private Dialog reports(UUID targetUuid, String name) {

        List<Report> reports = plugin.getReportManager().reportsFor(targetUuid);

        var body = Component.text();
        if (reports.isEmpty()) {
            body.append(Messages.INSPECT_NO_REPORTS);
        } else {
            body.append(Messages.inspectReportsHeader(reports.size()));
            for (int i = 0; i < reports.size() && i < MAX_REPORT_LINES; i++) {
                body.append(Component.newline()).append(Messages.reportLoreLine(reports.get(i)));
            }
            if (reports.size() > MAX_REPORT_LINES) {
                body.append(Component.newline()).append(Messages.reportsMore(reports.size() - MAX_REPORT_LINES));
            }
        }

        return dialog(Messages.inspectSubTitle(name, "Reports"), body.build(), List.of(), back(targetUuid, name));
    }

    // ================================================================
    //                             HELPERS
    // ================================================================

    private SusPlayer susPlayer(UUID uuid, String name) {
        SusPlayer cached = plugin.getSusManager().getPlayer(uuid);
        return cached != null ? cached : new SusPlayer(uuid, name, List.of());
    }

    private Dialog dialog(Component title, Component body, List<ActionButton> buttons, ActionButton exit) {
        DialogBase base = DialogBase.builder(title)
                .canCloseWithEscape(true)
                .pause(false)
                .afterAction(DialogBase.DialogAfterAction.NONE)
                .body(List.of(DialogBody.plainMessage(body, BODY_WIDTH)))
                .build();

        // multi_action needs at least one button; text-only pages are a notice with just the exit button.
        DialogType type = buttons.isEmpty()
                ? DialogType.notice(exit)
                : DialogType.multiAction(buttons, exit, 2);

        return Dialog.create(factory -> factory.empty()
                .base(base)
                .type(type));
    }

    private ActionButton back(UUID targetUuid, String name) {
        return ActionButton.create(Messages.SUS_DIALOG_BACK, null, BUTTON_WIDTH,
                click(staff -> staff.showDialog(main(staff, targetUuid, name))));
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
}
