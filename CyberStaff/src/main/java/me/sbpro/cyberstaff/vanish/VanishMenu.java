package me.sbpro.cyberstaff.vanish;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import me.sbpro.cyberstaff.CyberStaff;
import me.sbpro.cyberstaff.Messages;
import net.kyori.adventure.text.event.ClickCallback;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * /vanish dialog.
 *
 * Row 1:  [Vanish: on/off]   [Reset Settings]
 * Rows 2+: one button per VanishRule, two per row
 * Bottom: [Close]
 *
 * Every toggle re-opens the dialog so the labels show the new state.
 */
public final class VanishMenu {

    private static final int BUTTON_WIDTH = 150;
    private static final int COLUMNS = 2;

    private final CyberStaff plugin;
    private final VanishManager vanish;

    public VanishMenu(CyberStaff plugin, VanishManager vanish) {
        this.plugin = plugin;
        this.vanish = vanish;
    }

    /** Players who opened /vanish from the staff hub: Close/Esc takes them back there. */
    private final java.util.Map<java.util.UUID, Runnable> returnTo = new java.util.HashMap<>();

    public void open(Player player) {
        returnTo.remove(player.getUniqueId());
        // One tick later avoids client timing hitches when run from a command.
        plugin.getServer().getScheduler().runTask(plugin, () -> player.showDialog(create(player)));
    }

    /** Opens the menu; Close/Esc runs {@code back} (e.g. re-opens the staff hub). */
    public void open(Player player, Runnable back) {
        returnTo.put(player.getUniqueId(), back);
        plugin.getServer().getScheduler().runTask(plugin, () -> player.showDialog(create(player)));
    }

    private Dialog create(Player player) {

        DialogBase base = DialogBase.builder(Messages.VANISH_MENU_TITLE)
                .canCloseWithEscape(true)
                .pause(false)
                .afterAction(DialogBase.DialogAfterAction.NONE)
                .body(List.of(DialogBody.plainMessage(Messages.VANISH_MENU_BODY, 300)))
                .build();

        List<ActionButton> buttons = new ArrayList<>();

        // Row 1: vanish toggle + reset
        buttons.add(ActionButton.create(
                Messages.vanishMenuToggleLabel(vanish.isVanished(player)),
                Messages.VANISH_MENU_TOGGLE_TOOLTIP,
                BUTTON_WIDTH,
                refreshing(clicked -> {
                    if (vanish.isLocked(clicked)) {
                        clicked.sendMessage(Messages.VANISH_LOCKED_STAFF_MODE);
                    } else if (vanish.isVanished(clicked)) {
                        vanish.unvanish(clicked);
                        clicked.sendMessage(Messages.VANISH_DISABLED);
                    } else {
                        vanish.vanish(clicked);
                        clicked.sendMessage(Messages.VANISH_ENABLED);
                    }
                })
        ));

        buttons.add(ActionButton.create(
                Messages.VANISH_MENU_RESET_LABEL,
                Messages.VANISH_MENU_RESET_TOOLTIP,
                BUTTON_WIDTH,
                refreshing(clicked -> {
                    vanish.resetRules(clicked);
                    clicked.sendMessage(Messages.VANISH_RULES_RESET);
                })
        ));

        // Rows below: the rules, two per row
        for (VanishRule rule : VanishRule.values()) {
            buttons.add(ActionButton.create(
                    Messages.vanishMenuRuleLabel(rule.label(), vanish.rule(player, rule)),
                    Messages.vanishMenuRuleTooltip(rule.description(), rule.defaultValue()),
                    BUTTON_WIDTH,
                    refreshing(clicked -> vanish.setRule(clicked, rule, !vanish.rule(clicked, rule)))
            ));
        }

        // Close (and Esc): back to the staff hub if opened from there, otherwise just close.
        boolean fromHub = returnTo.containsKey(player.getUniqueId());
        ActionButton close = ActionButton.create(
                fromHub ? Messages.GUIDE_BACK : Messages.VANISH_MENU_CLOSE_LABEL,
                null,
                BUTTON_WIDTH,
                click(clicked -> {
                    Runnable back = returnTo.remove(clicked.getUniqueId());
                    if (back != null) {
                        back.run();
                    } else {
                        clicked.closeDialog();
                    }
                })
        );

        return Dialog.create(factory -> factory.empty()
                .base(base)
                .type(DialogType.multiAction(buttons, close, COLUMNS)));
    }

    /** Runs the action, then re-opens the menu with updated labels. */
    private DialogAction refreshing(Consumer<Player> action) {
        return click(player -> {
            action.accept(player);
            plugin.getServer().getScheduler().runTask(plugin, () -> player.showDialog(create(player)));
        });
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
