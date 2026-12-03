package me.sbpro.cyberchat.chatcolor;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.dialog.DialogResponseView;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import me.sbpro.cyberchat.Messages;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * The /chatcolor dialog (Bold + Custom on the top row, then every preset colour, 2 per row)
 * and the custom hex dialog. Every click re-checks the permission and reopens the menu.
 */
public class ChatColorMenu {

    public static final String CUSTOM_PERMISSION = "cyber.chatcolor.custom";
    private static final String BOLD_PERMISSION = "cyber.chatcolor.bold";

    private static final String HEX_INPUT = "hex";
    private static final int MENU_BUTTON_WIDTH = 250;
    private static final int CUSTOM_BUTTON_WIDTH = 100;

    /** Set on the player by CyberSurvival's /settings right before it runs /chatcolor. */
    public static final String FROM_SETTINGS_METADATA = "cyber_chatcolor_from_settings";

    // Players whose menu was opened from /settings (gets a Back button)
    private static final Set<UUID> FROM_SETTINGS = ConcurrentHashMap.newKeySet();

    static void setFromSettings(Player player, boolean fromSettings) {
        if (fromSettings) {
            FROM_SETTINGS.add(player.getUniqueId());
        } else {
            FROM_SETTINGS.remove(player.getUniqueId());
        }
    }

    static void forget(UUID uuid) {
        FROM_SETTINGS.remove(uuid);
    }

    public static void open(Player player, ChatColorManager manager) {
        player.showDialog(createDialog(player, manager));
    }

    // ==========================================
    // Main menu
    // ==========================================

    private static Dialog createDialog(Player player, ChatColorManager manager) {
        UUID uuid = player.getUniqueId();
        PlayerChatColor current = manager.getColor(uuid);
        boolean canUseCustom = player.hasPermission(CUSTOM_PERMISSION);
        boolean canUseBold = player.hasPermission(BOLD_PERMISSION);

        // A custom colour only counts as active while they still have the permission for it.
        TextColor custom = canUseCustom ? manager.getCustomColor(uuid) : null;

        List<ActionButton> buttons = new ArrayList<>();

        // Bold toggle
        buttons.add(button(
                Messages.boldButton(canUseBold, manager.isBold(uuid)),
                canUseBold ? Messages.TOGGLE_BOLD_HINT : Messages.NO_PERMISSION_HINT,
                MENU_BUTTON_WIDTH,
                clicked -> {
                    if (!clicked.hasPermission(BOLD_PERMISSION)) {
                        denyAndReopen(clicked, manager, Messages.NO_PERMISSION_BOLD);
                        return;
                    }
                    boolean newValue = !manager.isBold(clicked.getUniqueId());
                    manager.setBold(clicked.getUniqueId(), newValue);
                    clicked.sendMessage(Messages.boldToggled(newValue));
                    clicked.playSound(clicked.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1, 1);
                    open(clicked, manager);
                }));

        // Custom hex
        buttons.add(button(
                Messages.customButton(canUseCustom, custom),
                canUseCustom ? Messages.CUSTOM_HINT : Messages.NO_PERMISSION_HINT,
                MENU_BUTTON_WIDTH,
                clicked -> {
                    if (!clicked.hasPermission(CUSTOM_PERMISSION)) {
                        denyAndReopen(clicked, manager, Messages.NO_PERMISSION_CUSTOM);
                        return;
                    }
                    openCustom(clicked, manager);
                }));

        // Preset colours
        for (PlayerChatColor color : PlayerChatColor.values()) {
            boolean hasPermission = player.hasPermission(color.getPermission());
            boolean selected = custom == null && current == color;

            buttons.add(button(
                    Messages.colorButton(color.getDisplay(), color.getColor(), hasPermission, selected),
                    hasPermission ? Messages.selectColorHint(color.getDisplay()) : Messages.NO_PERMISSION_HINT,
                    MENU_BUTTON_WIDTH,
                    clicked -> {
                        // Without permission their current colour is left as it was.
                        if (!clicked.hasPermission(color.getPermission())) {
                            denyAndReopen(clicked, manager, Messages.NO_PERMISSION_COLOR);
                            return;
                        }
                        manager.setColor(clicked.getUniqueId(), color);
                        clicked.sendMessage(Messages.chatColorUpdated(color.getDisplay(), color.getColor()));
                        clicked.playSound(clicked.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1, 1);
                        open(clicked, manager);
                    }));
        }

        // Back to /settings (only when opened from there)
        ActionButton backButton = FROM_SETTINGS.contains(uuid)
                ? button(Messages.SETTINGS_BACK, Messages.SETTINGS_BACK_HINT, MENU_BUTTON_WIDTH, clicked -> {
                    FROM_SETTINGS.remove(clicked.getUniqueId());
                    clicked.performCommand("settings");
                })
                : null;

        return Dialog.create(builder -> builder.empty()
                .base(DialogBase.builder(Messages.DIALOG_TITLE).canCloseWithEscape(true).build())
                .type(DialogType.multiAction(buttons, backButton, 2)));
    }

    // ==========================================
    // Custom hex dialog
    // ==========================================

    public static void openCustom(Player player, ChatColorManager manager) {
        TextColor current = manager.getCustomColor(player.getUniqueId());

        // Valid colour -> back to the main menu, invalid -> this dialog again.
        ActionButton confirm = button(Messages.CUSTOM_CONFIRM, Messages.CUSTOM_CONFIRM_HINT, CUSTOM_BUTTON_WIDTH,
                (clicked, response) -> {
                    if (applyCustom(clicked, manager, response.getText(HEX_INPUT))) {
                        open(clicked, manager);
                    } else {
                        openCustom(clicked, manager);
                    }
                });

        ActionButton back = button(Messages.CUSTOM_BACK, null, CUSTOM_BUTTON_WIDTH, clicked -> open(clicked, manager));

        DialogInput hexInput = DialogInput.text(HEX_INPUT, Messages.CUSTOM_INPUT_LABEL)
                .initial(current == null ? "#" : current.asHexString().toUpperCase())
                .maxLength(7)
                .build();

        player.showDialog(Dialog.create(builder -> builder.empty()
                .base(DialogBase.builder(Messages.CUSTOM_DIALOG_TITLE)
                        .canCloseWithEscape(true)
                        .inputs(List.of(hexInput))
                        .build())
                .type(DialogType.confirmation(confirm, back))));
    }

    /**
     * Validates and saves a custom hex colour.
     * Used by the dialog and by /chatcolor &lt;hex&gt;.
     *
     * @return true if the colour was set
     */
    public static boolean applyCustom(Player player, ChatColorManager manager, String input) {
        if (!player.hasPermission(CUSTOM_PERMISSION)) {
            deny(player, Messages.NO_PERMISSION_CUSTOM);
            return false;
        }

        TextColor color = ChatColorManager.parseHex(input);
        if (color == null) {
            deny(player, Messages.INVALID_HEX);
            return false;
        }

        manager.setCustomColor(player.getUniqueId(), color);
        player.sendMessage(Messages.chatColorUpdated(color.asHexString().toUpperCase(), color));
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1, 1);
        return true;
    }

    // ==========================================
    // Helpers
    // ==========================================

    private static void deny(Player player, Component message) {
        player.sendMessage(message);
        player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1, 1);
    }

    private static void denyAndReopen(Player player, ChatColorManager manager, Component message) {
        deny(player, message);
        open(player, manager);
    }

    /** A reusable dialog button that runs only for players. */
    private static ActionButton button(Component label, Component hint, int width, Consumer<Player> onClick) {
        return button(label, hint, width, (player, response) -> onClick.accept(player));
    }

    private static ActionButton button(Component label, Component hint, int width,
                                       BiConsumer<Player, DialogResponseView> onClick) {
        return ActionButton.create(label, hint, width, DialogAction.customClick(
                (response, audience) -> {
                    if (audience instanceof Player player) {
                        onClick.accept(player, response);
                    }
                },
                ClickCallback.Options.builder().uses(ClickCallback.UNLIMITED_USES).build()));
    }
}
