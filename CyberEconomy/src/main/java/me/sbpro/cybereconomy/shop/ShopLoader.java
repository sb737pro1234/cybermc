package me.sbpro.cybereconomy.shop;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;
import java.util.stream.Stream;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import me.sbpro.cybereconomy.shop.config.ConfigItems;
import me.sbpro.cybereconomy.shop.config.NavBar;
import me.sbpro.cybereconomy.shop.config.ShopSettings;
import me.sbpro.cybereconomy.shop.config.Text;
import me.sbpro.cybereconomy.shop.economy.ShopEconomy;

/** Reads /sections/ and /shops/ (copying the default shops on first start). */
final class ShopLoader {

    /** The default shop files inside the jar, copied when /sections/ doesn't exist yet. */
    private static final String[] DEFAULT_FILES = {
            "ArmorTrims.yml", "CoinShop.yml", "Crops.yml", "Decoration.yml", "Dyes.yml", "Enchantments.yml", "End.yml", "Food.yml",
            "Halloween.yml", "Logs.yml", "Miscellaneous.yml", "Mobs.yml", "Nether.yml", "Ores.yml", "Overworld.yml",
            "Planks.yml", "Potions.yml", "PvP.yml", "Redstone.yml"
    };

    private final JavaPlugin plugin;
    private final ShopSettings settings;
    private final Map<String, ShopEconomy> economies;
    private final ShopEconomy defaultEconomy;
    private final Logger logger;

    ShopLoader(JavaPlugin plugin, ShopSettings settings, Map<String, ShopEconomy> economies, ShopEconomy defaultEconomy) {
        this.plugin = plugin;
        this.settings = settings;
        this.economies = economies;
        this.defaultEconomy = defaultEconomy;
        this.logger = plugin.getLogger();
    }

    /** All enabled sections by lowercase id, in file order. */
    Map<String, ShopSection> load() throws IOException {
        Path sectionsFolder = plugin.getDataFolder().toPath().resolve("sections");
        Path shopsFolder = plugin.getDataFolder().toPath().resolve("shops");

        if (!Files.exists(sectionsFolder)) {
            for (String file : DEFAULT_FILES) {
                plugin.saveResource("sections/" + file, false);
                // Command sections (like CoinShop) have no shop file
                if (plugin.getResource("shops/" + file) != null) plugin.saveResource("shops/" + file, false);
            }
            logger.info("Created the default shop sections in /sections/ and /shops/");
        }

        List<Path> files;
        try (Stream<Path> walk = Files.walk(sectionsFolder)) {
            files = walk.filter(path -> path.toString().toLowerCase(Locale.ROOT).endsWith(".yml"))
                    .sorted()
                    .toList();
        }

        Map<String, ShopSection> sections = new LinkedHashMap<>();
        for (Path file : files) {
            String relative = sectionsFolder.relativize(file).toString().replace(File.separatorChar, '/');
            String id = file.getFileName().toString();
            id = id.substring(0, id.length() - 4);

            if (sections.containsKey(id.toLowerCase(Locale.ROOT))) {
                logger.warning("Skipping sections/" + relative + ": another section is already called '" + id + "'");
                continue;
            }

            YamlConfiguration config = YamlConfiguration.loadConfiguration(file.toFile());
            if (!config.getBoolean("enable", true)) continue;

            ShopSection section = new ShopSection(id, config, navBar(config), economy(config, relative));

            Path shopFile = shopsFolder.resolve(relative);
            if (Files.exists(shopFile)) {
                loadPages(section, YamlConfiguration.loadConfiguration(shopFile.toFile()), "shops/" + relative);
            } else if (!section.displayItem() && !section.hasCommands()) {
                logger.warning("No shops/" + relative + " found for section '" + id + "', it has no items.");
            }

            sections.put(id.toLowerCase(Locale.ROOT), section);
        }

        // Warn about items that open sections which don't exist
        for (ShopSection section : sections.values()) {
            for (ShopPage page : section.pages()) {
                for (ShopItem item : page.items()) {
                    if (item.isLink() && !sections.containsKey(item.linkedSection().toLowerCase(Locale.ROOT))) {
                        logger.warning("Item " + section.id() + " -> " + item.location()
                                + " opens section '" + item.linkedSection() + "' which doesn't exist (or is disabled).");
                    }
                }
            }
        }

        return sections;
    }

    private NavBar navBar(ConfigurationSection config) {
        ConfigurationSection nav = config.getConfigurationSection("nav-bar");
        String mode = nav == null ? "INHERIT" : nav.getString("mode", "INHERIT").toUpperCase(Locale.ROOT);
        return switch (mode) {
            case "SELF" -> NavBar.parse(nav, true, logger);
            case "DISABLED" -> NavBar.DISABLED;
            default -> settings.shopsNav;
        };
    }

    private ShopEconomy economy(ConfigurationSection config, String relative) {
        String name = config.getString("economy");
        if (name == null) return defaultEconomy;

        ShopEconomy economy = economies.get(name.toUpperCase(Locale.ROOT));
        if (economy == null) {
            logger.warning("Unknown or unavailable economy '" + name + "' in sections/" + relative
                    + ", using " + defaultEconomy.id());
            return defaultEconomy;
        }
        return economy;
    }

    private void loadPages(ShopSection section, YamlConfiguration shop, String file) {
        ConfigurationSection pages = shop.getConfigurationSection("pages");
        if (pages == null) return;

        int index = 0;
        for (String pageKey : pages.getKeys(false)) {
            if (index >= settings.maxPages) {
                logger.warning(file + " has more than " + settings.maxPages + " pages (max-shop-pages), the rest are skipped.");
                break;
            }

            ConfigurationSection pageConfig = pages.getConfigurationSection(pageKey);
            if (pageConfig == null) continue;

            ShopPage page = new ShopPage(pageKey, pageConfig.getInt("gui-rows", 0), pageConfig.getString("title"));
            ConfigurationSection items = pageConfig.getConfigurationSection("items");
            if (items != null) {
                for (String key : items.getKeys(false)) {
                    ConfigurationSection spec = items.getConfigurationSection(key);
                    if (spec == null) continue;

                    ShopItem item = item(section, index, pageKey, key, spec, file + " -> " + pageKey + ".items." + key);
                    if (item != null) page.items().add(item);
                }
            }

            layout(section, page, file);
            section.pages().add(page);
            index++;
        }
    }

    private ShopItem item(ShopSection section, int pageIndex, String pageKey, String key, ConfigurationSection spec, String where) {
        ItemStack template = ConfigItems.base(spec, Map.of(), null, settings.unsafeEnchants, logger, where);
        if (template == null) return null;

        String displayName = spec.getString("displayname");
        List<String> lore = spec.getStringList("lore");
        template.editMeta(meta -> {
            if (displayName != null) {
                if (displayName.isBlank()) {
                    meta.setHideTooltip(true);
                } else {
                    meta.displayName(Text.parse(displayName));
                }
            }
            if (settings.boughtItemsLore && !lore.isEmpty()) meta.lore(Text.lines(lore, Map.of()));
        });

        String shopName = spec.getString("name", displayName);
        Double buy = spec.contains("buy") ? spec.getDouble("buy") : null;
        Double sell = spec.contains("sell") ? spec.getDouble("sell") : null;
        int slot = spec.contains("slot") ? spec.getInt("slot") - 1 : -1;

        return new ShopItem(section, pageIndex, pageKey, key, slot, template, shopName, lore, buy, sell,
                spec.getStringList("commands"), spec.getString("section"));
    }

    /** Works out the page size and gives every item its slot. */
    private void layout(ShopSection section, ShopPage page, String file) {
        int navRows = section.navBar().enabled() ? 1 : 0;
        List<String> layout = section.itemLayout();

        int rows;
        if (page.configRows() > 0) {
            rows = page.configRows();
        } else if (!layout.isEmpty()) {
            rows = layout.size();
        } else {
            rows = (int) Math.ceil(page.items().size() / 9D) + navRows;
        }
        rows = Math.max(1 + navRows, Math.min(6, rows));
        page.rows(rows);

        int contentSlots = (rows - navRows) * 9;
        List<Integer> freeSlots = new ArrayList<>();
        if (layout.isEmpty()) {
            for (int slot = 0; slot < contentSlots; slot++) freeSlots.add(slot);
        } else {
            for (int row = 0; row < layout.size(); row++) {
                String[] tokens = layout.get(row).trim().split("\\s+");
                for (int column = 0; column < Math.min(9, tokens.length); column++) {
                    int slot = row * 9 + column;
                    if (tokens[column].equals("1") && slot < contentSlots) freeSlots.add(slot);
                }
            }
        }

        Set<Integer> used = new HashSet<>();
        List<ShopItem> unplaced = new ArrayList<>();

        // Items with their own slot first
        for (ShopItem item : page.items()) {
            int slot = item.configSlot();
            if (slot < 0) {
                unplaced.add(item);
            } else if (slot >= contentSlots || used.contains(slot)) {
                logger.warning(file + " -> " + item.location() + ": slot " + (slot + 1)
                        + " is taken or outside the page (1 - " + contentSlots + "), item skipped.");
            } else {
                place(page, item, slot, used);
            }
        }

        int next = 0;
        for (ShopItem item : unplaced) {
            while (next < freeSlots.size() && used.contains(freeSlots.get(next))) next++;
            if (next >= freeSlots.size()) {
                logger.warning(file + " -> " + item.location() + " doesn't fit on page '" + page.key()
                        + "' (" + freeSlots.size() + " item slots), item skipped.");
                continue;
            }
            place(page, item, freeSlots.get(next++), used);
        }

        page.items().removeIf(item -> item.slot() < 0);
    }

    private static void place(ShopPage page, ShopItem item, int slot, Set<Integer> used) {
        item.slot(slot);
        page.bySlot().put(slot, item);
        used.add(slot);
    }
}
