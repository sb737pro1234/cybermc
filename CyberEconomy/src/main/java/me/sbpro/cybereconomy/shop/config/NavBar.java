package me.sbpro.cybereconomy.shop.config;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/** A navigation bar (the bottom row of a shop menu) read from the config. */
public final class NavBar {

    public static final NavBar DISABLED = new NavBar(false, null, List.of(), "disabled");

    private final boolean enabled;
    private final ConfigurationSection fill;
    private final List<NavItem> items;
    private final String path;

    private NavBar(boolean enabled, ConfigurationSection fill, List<NavItem> items, String path) {
        this.enabled = enabled;
        this.fill = fill;
        this.items = items;
        this.path = path;
    }

    /** One button of the bar. Position is 0 - 8 in the row. */
    private record NavItem(int position, ConfigurationSection spec, String action,
                           boolean paginated, ConfigurationSection orElse) {}

    public static NavBar parse(ConfigurationSection section, boolean defaultEnabled, Logger logger) {
        if (section == null) return DISABLED;

        List<NavItem> items = new ArrayList<>();
        ConfigurationSection itemsSection = section.getConfigurationSection("items");
        if (itemsSection != null) {
            for (String key : itemsSection.getKeys(false)) {
                ConfigurationSection spec = itemsSection.getConfigurationSection(key);
                if (spec == null) continue;

                int position = spec.contains("slot") ? spec.getInt("slot") : parseInt(key);
                if (position < 1 || position > 9) {
                    logger.warning("Navigation bar item '" + key + "' at " + section.getCurrentPath()
                            + " needs a position 1 - 9 (its key or 'slot').");
                    continue;
                }

                ConfigurationSection paginated = spec.getConfigurationSection("paginated");
                boolean isPaginated = paginated != null && paginated.getBoolean("enabled");
                ConfigurationSection orElse = paginated == null ? null : paginated.getConfigurationSection("orElse");

                // Bedrock only buttons are never shown (no Bedrock support)
                if (spec.getBoolean("onlyEnableForGeyserPlayers")) {
                    if (orElse != null) items.add(new NavItem(position - 1, orElse, null, false, null));
                    continue;
                }

                items.add(new NavItem(position - 1, spec, spec.getString("action"), isPaginated, orElse));
            }
        }

        return new NavBar(section.getBoolean("enabled", defaultEnabled), section.getConfigurationSection("fill-item"),
                items, section.getCurrentPath());
    }

    public boolean enabled() {
        return enabled;
    }

    /**
     * Draws the bar into the last row of the inventory and returns the action for each slot that has one.
     * Empty spots get the bar's own fill item, or {@code fallbackFill}.
     */
    public Map<Integer, String> render(Inventory inventory, Player player, int page, int pages,
                                       Map<String, String> placeholders, ItemStack fallbackFill, Logger logger) {
        Map<Integer, String> actions = new HashMap<>();
        if (!enabled) return actions;

        int rowStart = inventory.getSize() - 9;
        ItemStack fillItem = fill == null ? fallbackFill
                : ConfigItems.menuItem(fill, placeholders, player, logger, path + ".fill-item");

        for (int i = 0; i < 9; i++) {
            inventory.setItem(rowStart + i, fillItem == null ? null : fillItem.clone());
        }

        for (NavItem item : items) {
            ConfigurationSection spec = item.spec();
            String action = item.action();

            if (item.paginated() && !hasTarget(action, page, pages)) {
                spec = item.orElse();
                action = null;
            }

            ItemStack stack = spec == null ? null
                    : ConfigItems.menuItem(spec, placeholders, player, logger, path + ".items");
            int slot = rowStart + item.position();

            if (stack != null) {
                inventory.setItem(slot, stack);
            } else if (spec != null) {
                // An AIR button leaves the spot empty
                inventory.setItem(slot, null);
            }
            if (action != null) actions.put(slot, action.toUpperCase());
        }
        return actions;
    }

    /** Page buttons only show when there's a page to go to, other paginated buttons when there's more than one page. */
    private static boolean hasTarget(String action, int page, int pages) {
        if (action == null) return pages > 1;
        return switch (action.toUpperCase()) {
            case "PAGE_BACK" -> page > 0;
            case "PAGE_NEXT" -> page < pages - 1;
            default -> pages > 1;
        };
    }

    private static int parseInt(String value) {
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException exception) {
            return -1;
        }
    }
}
