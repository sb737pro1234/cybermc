package me.sbpro.cybervoicechatmusic.util;

import java.util.List;
import java.util.function.Consumer;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import me.sbpro.cybervoicechatmusic.Messages;

/** Asks for text in a dialog with a text box, Confirm and Cancel (Esc is off so one of them always runs). */
public final class TextInput {

    private static final String KEY = "text";
    private static final int BUTTON_WIDTH = 100;

    private TextInput() {}

    /**
     * Opens the dialog. Confirm with text calls {@code onSubmit} (trimmed; blank just reopens it), Cancel calls
     * {@code onCancel}. Both run on the main thread, a tick later, so they can open menus.
     *
     * @param label shown above the text box, or null for none
     */
    public static void open(Plugin plugin, Player player, Component title, Component label, String initial,
                            int maxLength, Consumer<String> onSubmit, Runnable onCancel) {
        ClickCallback.Options once = ClickCallback.Options.builder().uses(1).build();

        ActionButton confirm = ActionButton.create(Messages.TEXT_INPUT_CONFIRM, null, BUTTON_WIDTH,
                DialogAction.customClick((response, audience) -> {
                    String text = response.getText(KEY);
                    String trimmed = text == null ? "" : text.trim();
                    Bukkit.getScheduler().runTask(plugin, () -> {
                        if (!player.isOnline()) return;
                        if (trimmed.isEmpty()) {
                            open(plugin, player, title, label, initial, maxLength, onSubmit, onCancel);
                        } else {
                            onSubmit.accept(trimmed);
                        }
                    });
                }, once));

        ActionButton cancel = ActionButton.create(Messages.TEXT_INPUT_CANCEL, null, BUTTON_WIDTH,
                DialogAction.customClick((response, audience) -> Bukkit.getScheduler().runTask(plugin, () -> {
                    if (player.isOnline()) onCancel.run();
                }), once));

        DialogInput input = DialogInput.text(KEY, label == null ? Component.empty() : label)
                .labelVisible(label != null)
                .initial(initial)
                .maxLength(maxLength)
                .build();

        player.closeInventory();
        player.showDialog(Dialog.create(builder -> builder.empty()
                .base(DialogBase.builder(title)
                        .canCloseWithEscape(false)
                        .inputs(List.of(input))
                        .build())
                .type(DialogType.confirmation(confirm, cancel))));
    }
}
