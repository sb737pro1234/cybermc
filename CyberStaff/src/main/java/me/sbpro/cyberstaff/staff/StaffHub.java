package me.sbpro.cyberstaff.staff;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import me.sbpro.cyberstaff.CyberStaff;
import me.sbpro.cyberstaff.Messages;
import me.sbpro.cyberstaff.commands.chatlock.ChatLockCommand;
import me.sbpro.cyberstaff.commands.staffguide.StaffGuideMenus;
import me.sbpro.cyberstaff.rollback.menu.RollbackMenus;
import me.sbpro.cyberstaff.util.MenuReturn;
import net.kyori.adventure.text.event.ClickCallback;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * /staff: the staff hub.
 *
 *   [Staff Mode: On/Off]   [Staff Chat: On/Off]
 *   [Vanish...]            [Manage Players]     <- needs staff mode
 *   [Punish a Player]      [Freeze All]         <- need staff mode
 *   [Clear Chat]           [Chat: Locked/Open]
 *   [Inventory Rollback]   [Lost Items]         <- Lost Items and Laggy Chunks are CyberServerUtils,
 *   [Laggy Chunks]         [Online Staff]          shown if you have them
 *   [Staff Guide]
 *   [Close]
 *
 * Toggles re-open the hub so the labels show the new state. Each button runs the real
 * command, so permissions and staff mode checks are the same as typing it.
 */
public final class StaffHub {

    private static final int BUTTON_WIDTH = 150;

    private final CyberStaff plugin;

    public StaffHub(CyberStaff plugin) {
        this.plugin = plugin;
    }

    public void open(Player player) {
        // Next tick: opening from a command or a closing inventory can drop the dialog.
        Bukkit.getScheduler().runTask(plugin, () -> player.showDialog(create(player)));
    }

    private Dialog create(Player player) {
        boolean staffMode = plugin.getStaffModeManager().isActive(player);
        boolean staffChat = plugin.getStaffChatManager().isEnabled(player);
        boolean vanished = plugin.getVanishManager().isVanished(player);

        List<ActionButton> buttons = new ArrayList<>();

        // Row 1: toggles
        buttons.add(button(Messages.hubToggle("Staff Mode", staffMode),
                "Needed to manage and punish players.", refreshing(p -> p.performCommand("staffmode"))));
        buttons.add(button(Messages.hubToggle("Staff Chat", staffChat),
                "Your chat messages only go to staff.", refreshing(p -> p.performCommand("staffchat"))));

        // Row 2
        buttons.add(button(Messages.hubToggle("Vanish", vanished),
                "Open the vanish menu (toggle + settings).", run(p -> plugin.getVanishMenu().open(p, () -> open(p)))));
        buttons.add(button(Messages.hubButton("Manage Players", staffMode),
                staffMode ? "SUS reasons, reports, flags and punishments (/players)."
                        : "Turn on staff mode first.",
                run(p -> plugin.getPlayersMenus().refreshAndOpenList(p))));

        // Row 3
        buttons.add(button(Messages.hubButton("Punish a Player", staffMode),
                staffMode ? "Pick a player and a reason (/offend)." : "Turn on staff mode first.",
                run(p -> MenuReturn.open(p, () -> p.performCommand("offend"), () -> open(p)))));
        buttons.add(button(Messages.hubButton("Freeze All", staffMode),
                staffMode ? "Freeze everyone online (run again to unfreeze)." : "Turn on staff mode first.",
                refreshing(p -> p.performCommand("freezeall"))));

        // Row 4: chat tools
        buttons.add(button(Messages.hubButton("Clear Chat", true), "Clear the public chat.",
                run(p -> MenuReturn.open(p, () -> p.performCommand("clearchat"), () -> open(p)))));
        buttons.add(button(Messages.hubChatLock(ChatLockCommand.chatLocked), "Lock or unlock the public chat.",
                refreshing(p -> p.performCommand("chatlock"))));

        // Row 5: getting items back (Lost Items is CyberServerUtils), then its lag tool
        boolean rollback = player.hasPermission(RollbackMenus.PERMISSION);
        buttons.add(button(Messages.hubButton("Inventory Rollback", rollback),
                rollback ? "Restore inventories from backups (/ir)." : "You don't have permission.",
                run(p -> plugin.getRollbackMenus().openPlayers(p, 0, () -> open(p)))));
        if (Bukkit.getPluginCommand("lostitems") != null && player.hasPermission("cyber.lostitems")) {
            buttons.add(button(Messages.hubButton("Lost Items", true), "Find and give back lost items.",
                    click(p -> p.showDialog(lostItems()))));
        }
        if (Bukkit.getPluginCommand("laggychunks") != null && player.hasPermission("cyber.laggychunks")) {
            buttons.add(button(Messages.hubButton("Laggy Chunks", true), "Chunks with the most entities.",
                    run(p -> MenuReturn.open(p, () -> p.performCommand("laggychunks"), () -> open(p)))));
        }

        // Row 6
        buttons.add(button(Messages.hubButton("Online Staff", true), "Who's on staff right now.",
                run(p -> Bukkit.dispatchCommand(p, "onlinestaff"))));
        buttons.add(button(Messages.hubButton("Staff Guide", true), "Commands and protocol.",
                run(p -> StaffGuideMenus.openMain(p, () -> open(p)))));

        ActionButton close = ActionButton.create(Messages.GUIDE_CLOSE, null, BUTTON_WIDTH, click(Player::closeDialog));

        DialogBase base = DialogBase.builder(Messages.HUB_TITLE)
                .canCloseWithEscape(true)
                .pause(false)
                .afterAction(DialogBase.DialogAfterAction.NONE)
                .body(List.of(DialogBody.plainMessage(Messages.hubBody(staffMode, vanished, staffChat), 320)))
                .build();

        return Dialog.create(factory -> factory.empty()
                .base(base)
                .type(DialogType.multiAction(buttons, close, 2)));
    }

    /**
     * Lost Items: where the items were lost. Only entity clears for now (more sources later).
     * Back/Esc returns to the hub; Esc in /lostitems returns here.
     */
    private Dialog lostItems() {
        List<ActionButton> buttons = List.of(
                button(Messages.hubButton("Entity Clear", true), "Items removed by entity clears (/lostitems).",
                        run(p -> MenuReturn.open(p, () -> p.performCommand("lostitems"), () -> p.showDialog(lostItems()))))
        );

        ActionButton back = ActionButton.create(Messages.GUIDE_BACK, null, BUTTON_WIDTH, click(this::open));

        DialogBase base = DialogBase.builder(Messages.HUB_LOST_ITEMS_TITLE)
                .canCloseWithEscape(true)
                .pause(false)
                .afterAction(DialogBase.DialogAfterAction.NONE)
                .body(List.of(DialogBody.plainMessage(Messages.HUB_LOST_ITEMS_BODY, 300)))
                .build();

        return Dialog.create(factory -> factory.empty()
                .base(base)
                .type(DialogType.multiAction(buttons, back, 1)));
    }

    /** Runs the action, then shows the hub again with updated labels. */
    private DialogAction refreshing(Consumer<Player> action) {
        return click(player -> {
            action.accept(player);
            open(player);
        });
    }

    /** Closes the hub and runs the action (it opens its own menu or chat output). */
    private DialogAction run(Consumer<Player> action) {
        return click(player -> {
            player.closeDialog();
            action.accept(player);
        });
    }

    private static ActionButton button(net.kyori.adventure.text.Component label, String tooltip, DialogAction action) {
        return ActionButton.create(label, Messages.susDialogTooltip(tooltip), BUTTON_WIDTH, action);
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
