package me.sbpro.cyberchat.chatcolor;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import me.sbpro.cyberchat.Messages;
import net.kyori.adventure.text.Component;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ChatColorMenu {

    public static final String CUSTOM_PERMISSION =
            "cyber.chatcolor.custom";

    private static final String HEX_INPUT = "hex";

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

    public static void open(
            Player player,
            ChatColorManager manager
    ) {
        player.showDialog(
                createDialog(player, manager)
        );
    }

    private static Dialog createDialog(
            Player player,
            ChatColorManager manager
    ) {

        // Bold + Custom go on the top row, the colours below them
        List<ActionButton> buttons = new ArrayList<>();
        List<ActionButton> colorButtons = new ArrayList<>();

        PlayerChatColor current =
                manager.getColor(
                        player.getUniqueId()
                );

        boolean canUseCustom =
                player.hasPermission(
                        CUSTOM_PERMISSION
                );

        /*
         * Only counts as active while they
         * still have the permission for it.
         */
        TextColor custom =
                canUseCustom
                        ? manager.getCustomColor(
                                player.getUniqueId()
                        )
                        : null;

        /*
         * =========================
         * CHAT COLOURS
         * =========================
         */

        for (PlayerChatColor color :
                PlayerChatColor.values()) {

            boolean hasPermission =
                    player.hasPermission(
                            color.getPermission()
                    );

            boolean selected =
                    custom == null
                            && current == color;

            Component name = Messages.colorButton(
                    color.getDisplay(), color.getColor(), hasPermission, selected);

            ActionButton button =
                    ActionButton.create(

                            name,

                            hasPermission
                                    ? Messages.selectColorHint(color.getDisplay())
                                    : Messages.NO_PERMISSION_HINT,

                            250,

                            DialogAction.customClick(

                                    (response, audience) -> {

                                        if (!(audience
                                                instanceof Player clickedPlayer)) {
                                            return;
                                        }

                                        /*
                                         * Check the permission again
                                         * when the player clicks.
                                         */
                                        if (!clickedPlayer
                                                .hasPermission(
                                                        color.getPermission()
                                                )) {

                                            /*
                                             * Do NOT change the player's
                                             * current colour.
                                             */
                                            clickedPlayer.sendMessage(Messages.NO_PERMISSION_COLOR);

                                            clickedPlayer.playSound(
                                                    clickedPlayer
                                                            .getLocation(),
                                                    Sound.ENTITY_VILLAGER_NO,
                                                    1,
                                                    1
                                            );

                                            /*
                                             * Reopen the menu.
                                             *
                                             * Because we haven't changed
                                             * their colour, their original
                                             * colour remains selected.
                                             */
                                            open(
                                                    clickedPlayer,
                                                    manager
                                            );

                                            return;
                                        }

                                        /*
                                         * Player has permission.
                                         *
                                         * Change their colour.
                                         */
                                        manager.setColor(
                                                clickedPlayer
                                                        .getUniqueId(),
                                                color
                                        );

                                        /*
                                         * Build the success message
                                         * as an Adventure Component so
                                         * the colour name can actually
                                         * have the selected colour.
                                         */
                                        clickedPlayer.sendMessage(
                                                Messages.chatColorUpdated(color.getDisplay(), color.getColor())
                                        );

                                        clickedPlayer.playSound(
                                                clickedPlayer
                                                        .getLocation(),
                                                Sound.ENTITY_PLAYER_LEVELUP,
                                                1,
                                                1
                                        );

                                        /*
                                         * Reopen the menu with the
                                         * newly selected colour.
                                         */
                                        open(
                                                clickedPlayer,
                                                manager
                                        );
                                    },

                                    ClickCallback.Options.builder()
                                            .uses(
                                                    ClickCallback
                                                            .UNLIMITED_USES
                                            )
                                            .build()
                            )
                    );

            colorButtons.add(button);
        }

        /*
         * =========================
         * CUSTOM HEX
         * =========================
         */

        ActionButton customButton =
                ActionButton.create(

                        Messages.customButton(canUseCustom, custom),

                        canUseCustom
                                ? Messages.CUSTOM_HINT
                                : Messages.NO_PERMISSION_HINT,

                        250,

                        DialogAction.customClick(

                                (response, audience) -> {

                                    if (!(audience
                                            instanceof Player clickedPlayer)) {
                                        return;
                                    }

                                    if (!clickedPlayer
                                            .hasPermission(
                                                    CUSTOM_PERMISSION
                                            )) {

                                        clickedPlayer.sendMessage(Messages.NO_PERMISSION_CUSTOM);

                                        clickedPlayer.playSound(
                                                clickedPlayer
                                                        .getLocation(),
                                                Sound.ENTITY_VILLAGER_NO,
                                                1,
                                                1
                                        );

                                        open(
                                                clickedPlayer,
                                                manager
                                        );

                                        return;
                                    }

                                    openCustom(
                                            clickedPlayer,
                                            manager
                                    );
                                },

                                ClickCallback.Options.builder()
                                        .uses(
                                                ClickCallback
                                                        .UNLIMITED_USES
                                        )
                                        .build()
                        )
                );

        /*
         * =========================
         * BOLD
         * =========================
         */

        boolean bold =
                manager.isBold(
                        player.getUniqueId()
                );

        boolean canUseBold =
                player.hasPermission(
                        "cyber.chatcolor.bold"
                );

        Component boldName = Messages.boldButton(canUseBold, bold);

        ActionButton boldButton =
                ActionButton.create(

                        boldName,

                        canUseBold
                                ? Messages.TOGGLE_BOLD_HINT
                                : Messages.NO_PERMISSION_HINT,

                        250,

                        DialogAction.customClick(

                                (response, audience) -> {

                                    if (!(audience
                                            instanceof Player clickedPlayer)) {
                                        return;
                                    }

                                    /*
                                     * Check the permission again
                                     * when clicked.
                                     */
                                    if (!clickedPlayer
                                            .hasPermission(
                                                    "cyber.chatcolor.bold"
                                            )) {

                                        clickedPlayer.sendMessage(Messages.NO_PERMISSION_BOLD);

                                        clickedPlayer.playSound(
                                                clickedPlayer
                                                        .getLocation(),
                                                Sound.ENTITY_VILLAGER_NO,
                                                1,
                                                1
                                        );

                                        open(
                                                clickedPlayer,
                                                manager
                                        );

                                        return;
                                    }

                                    /*
                                     * Toggle Bold.
                                     */
                                    boolean newValue =
                                            !manager.isBold(
                                                    clickedPlayer
                                                            .getUniqueId()
                                            );

                                    manager.setBold(
                                            clickedPlayer
                                                    .getUniqueId(),
                                            newValue
                                    );

                                    clickedPlayer.sendMessage(Messages.boldToggled(newValue));

                                    clickedPlayer.playSound(
                                            clickedPlayer
                                                    .getLocation(),
                                            Sound.ENTITY_EXPERIENCE_ORB_PICKUP,
                                            1,
                                            1
                                    );

                                    /*
                                     * Reopen the menu with the
                                     * updated Bold state.
                                     */
                                    open(
                                            clickedPlayer,
                                            manager
                                    );
                                },

                                ClickCallback.Options.builder()
                                        .uses(
                                                ClickCallback
                                                        .UNLIMITED_USES
                                        )
                                        .build()
                        )
                );

        buttons.add(boldButton);
        buttons.add(customButton);
        buttons.addAll(colorButtons);

        /*
         * =========================
         * BACK TO /settings
         * =========================
         */

        ActionButton backButton =
                FROM_SETTINGS.contains(player.getUniqueId())
                        ? ActionButton.create(
                                Messages.SETTINGS_BACK,
                                Messages.SETTINGS_BACK_HINT,
                                250,
                                DialogAction.customClick(
                                        (response, audience) -> {
                                            if (audience instanceof Player clickedPlayer) {
                                                FROM_SETTINGS.remove(clickedPlayer.getUniqueId());
                                                clickedPlayer.performCommand("settings");
                                            }
                                        },
                                        ClickCallback.Options.builder()
                                                .uses(ClickCallback.UNLIMITED_USES)
                                                .build()
                                )
                        )
                        : null;

        /*
         * =========================
         * DIALOG
         * =========================
         */

        return Dialog.create(builder -> builder
                .empty()
                .base(
                        DialogBase.builder(Messages.DIALOG_TITLE)
                                .canCloseWithEscape(true)
                                .build()
                )
                .type(
                        DialogType.multiAction(
                                buttons,
                                backButton,
                                2
                        )
                )
        );
    }

    /*
     * =========================
     * CUSTOM HEX DIALOG
     * =========================
     */

    public static void openCustom(
            Player player,
            ChatColorManager manager
    ) {

        TextColor current =
                manager.getCustomColor(
                        player.getUniqueId()
                );

        ActionButton confirm =
                ActionButton.create(

                        Messages.CUSTOM_CONFIRM,

                        Messages.CUSTOM_CONFIRM_HINT,

                        100,

                        DialogAction.customClick(

                                (response, audience) -> {

                                    if (!(audience
                                            instanceof Player clickedPlayer)) {
                                        return;
                                    }

                                    if (applyCustom(
                                            clickedPlayer,
                                            manager,
                                            response.getText(HEX_INPUT)
                                    )) {

                                        open(
                                                clickedPlayer,
                                                manager
                                        );

                                    } else {

                                        openCustom(
                                                clickedPlayer,
                                                manager
                                        );
                                    }
                                },

                                ClickCallback.Options.builder()
                                        .uses(
                                                ClickCallback
                                                        .UNLIMITED_USES
                                        )
                                        .build()
                        )
                );

        ActionButton back =
                ActionButton.create(

                        Messages.CUSTOM_BACK,

                        null,

                        100,

                        DialogAction.customClick(

                                (response, audience) -> {

                                    if (audience
                                            instanceof Player clickedPlayer) {

                                        open(
                                                clickedPlayer,
                                                manager
                                        );
                                    }
                                },

                                ClickCallback.Options.builder()
                                        .uses(
                                                ClickCallback
                                                        .UNLIMITED_USES
                                        )
                                        .build()
                        )
                );

        player.showDialog(
                Dialog.create(builder -> builder
                        .empty()
                        .base(
                                DialogBase.builder(Messages.CUSTOM_DIALOG_TITLE)
                                        .canCloseWithEscape(true)
                                        .inputs(List.of(
                                                DialogInput.text(
                                                                HEX_INPUT,
                                                                Messages.CUSTOM_INPUT_LABEL
                                                        )
                                                        .initial(
                                                                current == null
                                                                        ? "#"
                                                                        : current.asHexString().toUpperCase()
                                                        )
                                                        .maxLength(7)
                                                        .build()
                                        ))
                                        .build()
                        )
                        .type(
                                DialogType.confirmation(
                                        confirm,
                                        back
                                )
                        )
                )
        );
    }

    /**
     * Validates and saves a custom hex colour.
     * Used by the dialog and by /chatcolor <hex>.
     *
     * @return true if the colour was set
     */
    public static boolean applyCustom(
            Player player,
            ChatColorManager manager,
            String input
    ) {

        if (!player.hasPermission(
                CUSTOM_PERMISSION
        )) {

            player.sendMessage(Messages.NO_PERMISSION_CUSTOM);

            player.playSound(
                    player.getLocation(),
                    Sound.ENTITY_VILLAGER_NO,
                    1,
                    1
            );

            return false;
        }

        TextColor color =
                ChatColorManager.parseHex(input);

        if (color == null) {

            player.sendMessage(Messages.INVALID_HEX);

            player.playSound(
                    player.getLocation(),
                    Sound.ENTITY_VILLAGER_NO,
                    1,
                    1
            );

            return false;
        }

        manager.setCustomColor(
                player.getUniqueId(),
                color
        );

        player.sendMessage(
                Messages.chatColorUpdated(
                        color.asHexString().toUpperCase(),
                        color
                )
        );

        player.playSound(
                player.getLocation(),
                Sound.ENTITY_PLAYER_LEVELUP,
                1,
                1
        );

        return true;
    }
}