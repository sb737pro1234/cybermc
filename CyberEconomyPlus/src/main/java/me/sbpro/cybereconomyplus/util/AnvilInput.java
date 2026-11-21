package me.sbpro.cybereconomyplus.util;

import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import net.wesjd.anvilgui.AnvilGUI;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/** Asks for text in an anvil menu (same AnvilGUI setup as CyberHomes' rename menu). */
public final class AnvilInput {

    private AnvilInput() {}

    /**
     * Opens the anvil. Clicking the output with text calls {@code onSubmit}; closing it without submitting
     * calls {@code onCancel} (next tick, so it can open another menu).
     */
    public static void open(Plugin plugin, Player player, Component title, Material icon, String startText,
                            Consumer<String> onSubmit, Runnable onCancel) {
        boolean[] submitted = {false};

        new AnvilGUI.Builder()
                .plugin(plugin)
                .jsonTitle(GsonComponentSerializer.gson().serialize(title))
                .itemLeft(new ItemStack(icon))
                .text(startText)
                .onClose(state -> {
                    if (!submitted[0]) Bukkit.getScheduler().runTask(plugin, onCancel);
                })
                .onClick((slot, state) -> {
                    if (slot != AnvilGUI.Slot.OUTPUT) return Collections.emptyList();

                    String text = state.getText().trim();
                    if (text.isEmpty()) return List.of(AnvilGUI.ResponseAction.replaceInputText(startText));

                    submitted[0] = true;
                    return List.of(
                            AnvilGUI.ResponseAction.close(),
                            AnvilGUI.ResponseAction.run(() -> onSubmit.accept(text))
                    );
                })
                .open(player);
    }
}
