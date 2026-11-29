package me.sbpro.cybereconomy.shop.config;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

import io.papermc.paper.datacomponent.DataComponentType;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;


import org.bukkit.GameMode;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

/** Everything in config.yml, read once per (re)load. */
public final class ShopSettings {

    public enum SortOrder { SHOP_LOAD_ORDER, DESCENDING_SELL_PRICE, ASCENDING_SELL_PRICE }

    public enum MessageMode { CHAT, ACTION_BAR, BOTH }


    public final PriceFormat priceFormat;

    public final boolean transactionLog;
    public final boolean logPlayerTransactions;

    public final String defaultEconomy;
    public final ConfigurationSection currencyFormats;

    public final MessageMode messageMode;
    public final boolean dropRemaining;
    public final Set<GameMode> bannedGameModes;
    public final boolean useItemName;

    public final long clickCooldown;
    public final int mainMenuRows;
    public final ConfigurationSection mainMenuFill;
    public final int sellRows;

    public final NavBar mainMenuNav;
    public final NavBar shopsNav;
    public final NavBar sellNav;

    public final boolean allowRenamed;
    public final boolean allowLore;
    public final boolean matchMeta;
    public final SortOrder sortOrder;
    public final List<String> loreArrangement;
    public final ConfigurationSection loreLayout;
    public final boolean boughtItemsLore;
    public final boolean unsafeEnchants;
    public final Set<DataComponentType> ignoredComponents;
    public final int maxPages;


    public final boolean discountsEnabled;
    /** section (or "all") -> permission name -> percent */
    public final Map<String, Map<String, Double>> discounts;
    public final boolean multipliersEnabled;
    public final Map<String, Map<String, Double>> multipliers;

    public final boolean disableBackDirect;
    public final boolean disableBackConsole;

    public ShopSettings(FileConfiguration config, Logger logger) {
        priceFormat = new PriceFormat(
                config.getString("currency-format", "#,##0"),
                config.getString("locale", "en-US"),
                config.getBoolean("abbreviations.enabled"),
                config.getStringList("abbreviations.formats")
        );

        transactionLog = config.getBoolean("transaction-log", true);
        logPlayerTransactions = config.getBoolean("log-player-transactions", true);

        defaultEconomy = config.getString("economy-provider", "VAULT").toUpperCase(Locale.ROOT);
        currencyFormats = config.getConfigurationSection("currency-formats");

        messageMode = parseEnum(MessageMode.class, config.getString("transaction-messages"), MessageMode.BOTH);
        dropRemaining = config.getBoolean("drop-remaining-items-on-ground");
        bannedGameModes = EnumSet.noneOf(GameMode.class);
        for (String mode : config.getStringList("banned-gamemodes")) {
            try {
                bannedGameModes.add(GameMode.valueOf(mode.toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException exception) {
                logger.warning("Unknown gamemode '" + mode + "' in banned-gamemodes");
            }
        }
        useItemName = config.getBoolean("use-item-name", true);

        clickCooldown = Math.max(0, config.getLong("click-cooldown", 125));
        mainMenuRows = Math.max(1, Math.min(6, config.getInt("main-menu.gui-rows", 6)));
        ConfigurationSection fill = config.getConfigurationSection("main-menu.fill-item");
        mainMenuFill = fill != null && fill.getBoolean("enable", true) ? fill : null;
        sellRows = Math.max(2, Math.min(6, config.getInt("sellgui-screen.gui-rows", 6)));

        mainMenuNav = NavBar.parse(config.getConfigurationSection("main-menu-nav-bar"), true, logger);
        shopsNav = NavBar.parse(config.getConfigurationSection("shops-nav-bar"), true, logger);
        sellNav = NavBar.parse(config.getConfigurationSection("sellgui-nav-bar"), true, logger);

        allowRenamed = config.getBoolean("allow-renamed-items", true);
        allowLore = config.getBoolean("allow-lore-items", true);
        matchMeta = config.getBoolean("match-item-meta", true);
        sortOrder = parseEnum(SortOrder.class, config.getString("sort-items-by"), SortOrder.DESCENDING_SELL_PRICE);
        loreArrangement = config.getStringList("lore-arrangement");
        loreLayout = config.getConfigurationSection("display-lore-layout");
        boughtItemsLore = config.getBoolean("bought-items-lore", true);
        unsafeEnchants = config.getBoolean("allow-unsafe-enchants", true);
        maxPages = Math.max(1, config.getInt("max-shop-pages", 50));

        ignoredComponents = new HashSet<>();
        for (String name : config.getStringList("sold-items-ignored-NBTtags")) {
            NamespacedKey key = NamespacedKey.fromString(name.toLowerCase(Locale.ROOT));
            DataComponentType type = key == null ? null
                    : RegistryAccess.registryAccess().getRegistry(RegistryKey.DATA_COMPONENT_TYPE).get(key);
            if (type == null) {
                logger.warning("Unknown item component '" + name + "' in sold-items-ignored-NBTtags");
            } else {
                ignoredComponents.add(type);
            }
        }


        discountsEnabled = config.getBoolean("enable-discounts");
        discounts = percentages(config.getConfigurationSection("discounts"));
        multipliersEnabled = config.getBoolean("enable-sell-multipliers");
        multipliers = percentages(config.getConfigurationSection("sell-multipliers"));

        disableBackDirect = config.getBoolean("disable-back.direct-shop-command");
        disableBackConsole = config.getBoolean("disable-back.direct-shop-command-console");
    }

    /** The lore lines at display-lore-layout.<path> */
    public List<String> lore(String path) {
        if (loreLayout == null) return List.of();
        if (loreLayout.isList(path)) return loreLayout.getStringList(path);

        String single = loreLayout.getString(path);
        return single == null ? List.of() : List.of(single);
    }

    private static Map<String, Map<String, Double>> percentages(ConfigurationSection section) {
        Map<String, Map<String, Double>> result = new HashMap<>();
        if (section == null) return result;

        for (String shop : section.getKeys(false)) {
            ConfigurationSection entries = section.getConfigurationSection(shop);
            if (entries == null) continue;

            Map<String, Double> perms = new HashMap<>();
            for (String perm : entries.getKeys(false)) {
                perms.put(perm.toLowerCase(Locale.ROOT), entries.getDouble(perm));
            }
            result.put(shop.toLowerCase(Locale.ROOT), perms);
        }
        return result;
    }

    private static <E extends Enum<E>> E parseEnum(Class<E> type, String value, E fallback) {
        if (value == null) return fallback;
        try {
            return Enum.valueOf(type, value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            return fallback;
        }
    }
}
