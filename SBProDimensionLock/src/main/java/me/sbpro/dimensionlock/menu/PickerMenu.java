package me.sbpro.dimensionlock.menu;

import java.util.List;
import java.util.function.IntConsumer;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

import me.sbpro.dimensionlock.Messages;
import me.sbpro.dimensionlock.SBProDimensionLock;

/** A grid of choices (days, months, years, hours, minutes) with a back button on the last row. */
public final class PickerMenu extends Menu {

    public record Option(String label, int value, boolean selected, boolean enabled) {}

    private final UnlockTimeMenu parent;
    private final Material icon;
    private final List<Option> options;
    private final IntConsumer onPick;
    private final int back;

    public PickerMenu(SBProDimensionLock plugin, UnlockTimeMenu parent, String field, Material icon, List<Option> options, IntConsumer onPick) {
        super(plugin, size(options.size()), Messages.pickerTitle(field));
        this.parent = parent;
        this.icon = icon;
        this.options = options;
        this.onPick = onPick;
        this.back = inventory.getSize() - 9;
    }

    /** Enough rows for the options plus one for the back button. */
    private static int size(int count) {
        return Math.min(6, (count + 8) / 9 + 1) * 9;
    }

    @Override
    public void render(Player viewer) {
        fill();
        for (int i = 0; i < options.size() && i < back; i++) {
            Option option = options.get(i);
            inventory.setItem(i, item(option.enabled() ? icon : Material.GRAY_DYE,
                    Messages.optionName(option.label(), option.selected(), option.enabled()),
                    Messages.optionLore(option.selected(), option.enabled()), option.selected()));
        }
        inventory.setItem(back, item(Material.ARROW, Messages.BACK_NAME, List.of()));
    }

    @Override
    public void click(Player player, int slot, ClickType click) {
        if (slot == back) {
            player.playSound(Messages.SOUND_CLICK);
            later(() -> parent.open(player));
            return;
        }
        if (slot < 0 || slot >= options.size() || slot >= back) return;

        Option option = options.get(slot);
        if (!option.enabled()) {
            player.playSound(Messages.SOUND_DENY);
            return;
        }

        onPick.accept(option.value());
        player.playSound(Messages.SOUND_CLICK);
        later(() -> parent.open(player));
    }
}
