package me.sbpro.cybereconomy.shop.config;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

/** The item menu from menus.yml (opens when a shop item is clicked). */
public final class ItemMenuLayout {

    public static final int ROWS = 3;

    /** The six buttons, each filling a column. */
    public enum Button {
        SELL_INVENTORY(1, true),
        SELL_STACK(2, true),
        SELL_ONE(3, true),
        BUY_ONE(7, false),
        BUY_STACK(8, false),
        BUY_INVENTORY(9, false);

        private final int defaultColumn;
        private final boolean sell;

        Button(int defaultColumn, boolean sell) {
            this.defaultColumn = defaultColumn;
            this.sell = sell;
        }

        public boolean sell() {
            return sell;
        }

        /** sell-inventory, buy-one, ... */
        public String configKey() {
            return name().toLowerCase(Locale.ROOT).replace('_', '-');
        }
    }

    private final int itemSlot;
    private final int backSlot;
    private final ConfigurationSection back;
    private final Map<Button, ConfigurationSection> buttons = new EnumMap<>(Button.class);
    private final Map<Button, Integer> columns = new EnumMap<>(Button.class);

    public ItemMenuLayout(FileConfiguration config, Logger logger) {
        ConfigurationSection menu = config.getConfigurationSection("item-menu");
        if (menu == null) menu = config.createSection("item-menu");

        itemSlot = slot(menu.getInt("item-slot", 13), 13);
        back = menu.getConfigurationSection("back-button");
        backSlot = slot(back == null ? 22 : back.getInt("slot", 22), 22);

        for (Button button : Button.values()) {
            ConfigurationSection spec = menu.getConfigurationSection("buttons." + button.configKey());
            if (spec == null) {
                logger.warning("menus.yml is missing item-menu.buttons." + button.configKey());
                continue;
            }

            int column = spec.getInt("column", button.defaultColumn);
            if (column < 1 || column > 9) {
                logger.warning("item-menu.buttons." + button.configKey() + " needs a column 1 - 9 in menus.yml");
                column = button.defaultColumn;
            }
            buttons.put(button, spec);
            columns.put(button, column - 1);
        }
    }

    private static int slot(int value, int fallback) {
        return value >= 0 && value < ROWS * 9 ? value : fallback;
    }

    public int itemSlot() {
        return itemSlot;
    }

    public int backSlot() {
        return backSlot;
    }

    public ConfigurationSection back() {
        return back;
    }

    /** The button's config, or null if it's missing */
    public ConfigurationSection button(Button button) {
        return buttons.get(button);
    }

    /** The button's column (0 - 8) */
    public int column(Button button) {
        return columns.getOrDefault(button, button.defaultColumn - 1);
    }
}
