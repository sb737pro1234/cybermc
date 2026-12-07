package me.sbpro.cybereconomy.shop;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

import io.papermc.paper.datacomponent.DataComponentType;
import io.papermc.paper.datacomponent.DataComponentTypes;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;

import me.sbpro.cybereconomy.CyberEconomy;
import me.sbpro.cybereconomy.Messages;
import me.sbpro.cybereconomy.shop.config.ConfigItems;
import me.sbpro.cybereconomy.shop.config.ItemMenuLayout;
import me.sbpro.cybereconomy.shop.config.ShopSettings;
import me.sbpro.cybereconomy.shop.config.Text;
import me.sbpro.cybereconomy.shop.economy.CoinsShopEconomy;
import me.sbpro.cybereconomy.shop.economy.ShopEconomy;
import me.sbpro.cybereconomy.shop.economy.VaultShopEconomy;
import me.sbpro.cybereconomy.shop.menu.MainMenu;
import me.sbpro.cybereconomy.shop.menu.SectionMenu;
import me.sbpro.cybereconomy.shop.menu.ShopMenu;
import me.sbpro.cybereconomy.shop.menu.ItemMenu;

/** Loads the shop and holds everything the shop menus, /shop and /sell need. */
public final class ShopManager {

    public static final String ITEM_INDEX_PERMISSION = "cyber.shop.itemindexes";
    public static final String DISCOUNT_PREFIX = "cyber.shop.discount.";

    private final CyberEconomy plugin;
    private final Logger logger;

    private ShopSettings settings;
    private ItemMenuLayout itemMenuLayout;
    private Map<String, ShopSection> sections = Map.of();
    private Map<Material, List<ShopItem>> sellIndex = Map.of();
    private Map<Material, List<ShopItem>> buyIndex = Map.of();
    private Set<DataComponentType> ignoredForMatching = Set.of();
    private ShopEconomy defaultEconomy;
    private TransactionLog transactionLog;
    private final List<String> registeredPermissions = new ArrayList<>();
    private final ShopTransactions transactions;

    public ShopManager(CyberEconomy plugin) {
        this.plugin = plugin;
        this.logger = plugin.getLogger();
        this.transactions = new ShopTransactions(this);
    }

    // =============================================================
    // Loading
    // =============================================================

    /** (Re)loads config.yml and every shop section. Returns false if the shop couldn't load. */
    public boolean load() {
        closeMenus();

        try {
            plugin.saveDefaultConfig();
            plugin.reloadConfig();
            ShopSettings newSettings = new ShopSettings(plugin.getConfig(), logger);

            File menusFile = new File(plugin.getDataFolder(), "menus.yml");
            if (!menusFile.exists()) plugin.saveResource("menus.yml", false);
            ItemMenuLayout newItemMenu = new ItemMenuLayout(YamlConfiguration.loadConfiguration(menusFile), logger);

            Map<String, ShopEconomy> economies = economies(newSettings);
            ShopEconomy newDefault = economies.get(newSettings.defaultEconomy);
            if (newDefault == null) {
                logger.warning("economy-provider '" + newSettings.defaultEconomy + "' is not available, using VAULT.");
                newDefault = economies.get("VAULT");
            }

            Map<String, ShopSection> newSections = new ShopLoader(plugin, newSettings, economies, newDefault).load();

            settings = newSettings;
            itemMenuLayout = newItemMenu;
            defaultEconomy = newDefault;
            sections = newSections;
            transactionLog = new TransactionLog(plugin, newSettings.transactionLog, newSettings.logPlayerTransactions);

            ignoredForMatching = new HashSet<>(newSettings.ignoredComponents);
            if (newSettings.allowRenamed) ignoredForMatching.add(DataComponentTypes.CUSTOM_NAME);
            if (newSettings.allowLore) ignoredForMatching.add(DataComponentTypes.LORE);

            buildSellIndex();
            registerPermissions();

            int items = sections.values().stream()
                    .flatMap(section -> section.pages().stream())
                    .mapToInt(page -> page.bySlot().size())
                    .sum();
            logger.info("Loaded " + sections.size() + " shop sections with " + items + " items.");
            return true;
        } catch (Exception exception) {
            logger.log(Level.SEVERE, "Could not load the shop", exception);
            return false;
        }
    }

    private Map<String, ShopEconomy> economies(ShopSettings newSettings) {
        Map<String, ShopEconomy> economies = new HashMap<>();
        ConfigurationSection formats = newSettings.currencyFormats;

        economies.put("VAULT", new VaultShopEconomy(plugin.economy(),
                format(formats, "vault", "format", "$%price%"),
                format(formats, "vault", "friendly", "money"),
                newSettings.priceFormat));

        Plugin coins = plugin.getServer().getPluginManager().getPlugin("CyberCoins");
        if (coins != null && coins.isEnabled()) {
            economies.put("CYBERCOINS", CoinsShopEconomy.create(coins,
                    format(formats, "cybercoins", "format", "%price% Coins"),
                    format(formats, "cybercoins", "friendly", "coins"),
                    newSettings.priceFormat));
        }
        return economies;
    }

    private static String format(ConfigurationSection formats, String economy, String key, String fallback) {
        return formats == null ? fallback : formats.getString(economy + "." + key, fallback);
    }

    /** Sellable items by material, in the order /sell should try them (and buyable items, cheapest first, for /worth). */
    private void buildSellIndex() {
        Map<Material, List<ShopItem>> index = new HashMap<>();
        Map<Material, List<ShopItem>> buyable = new HashMap<>();
        for (ShopSection section : sections.values()) {
            for (ShopPage page : section.pages()) {
                for (ShopItem item : page.bySlot().values()) {
                    if (item.canSell()) index.computeIfAbsent(item.template().getType(), type -> new ArrayList<>()).add(item);
                    if (item.canBuy() && !item.isCommand()) {
                        buyable.computeIfAbsent(item.template().getType(), type -> new ArrayList<>()).add(item);
                    }
                }
            }
        }
        buyable.values().forEach(list -> list.sort(Comparator.comparingDouble(ShopItem::unitBuy)));
        buyIndex = buyable;

        Comparator<ShopItem> order = switch (settings.sortOrder) {
            case DESCENDING_SELL_PRICE -> Comparator.comparingDouble(ShopItem::unitSell).reversed();
            case ASCENDING_SELL_PRICE -> Comparator.comparingDouble(ShopItem::unitSell);
            case SHOP_LOAD_ORDER -> null;
        };
        if (order != null) index.values().forEach(list -> list.sort(order));
        sellIndex = index;
    }

    /** Section permissions are true by default, discount permissions false (even for OPs). */
    private void registerPermissions() {
        unregisterPermissions();

        for (ShopSection section : sections.values()) {
            register(section.permission(), "Allows opening the " + section.id() + " shop section.", PermissionDefault.TRUE);
        }
        for (Map<String, Double> perms : settings.discounts.values()) {
            perms.keySet().forEach(name -> register(DISCOUNT_PREFIX + name, "Shop discount '" + name + "'.", PermissionDefault.FALSE));
        }
    }

    private void register(String name, String description, PermissionDefault value) {
        PluginManager manager = plugin.getServer().getPluginManager();
        if (manager.getPermission(name) != null) return;

        manager.addPermission(new Permission(name, description, value));
        registeredPermissions.add(name);
    }

    public void unregisterPermissions() {
        PluginManager manager = plugin.getServer().getPluginManager();
        registeredPermissions.forEach(manager::removePermission);
        registeredPermissions.clear();
    }

    /** Closes every open shop menu (/sell menus sell their items as they close). */
    public void closeMenus() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getOpenInventory().getTopInventory().getHolder(false) instanceof ShopMenu) {
                player.closeInventory();
            }
        }
    }

    // =============================================================
    // Getters
    // =============================================================

    public CyberEconomy plugin() {
        return plugin;
    }

    public Logger logger() {
        return logger;
    }

    public ItemMenuLayout itemMenuLayout() {
        return itemMenuLayout;
    }

    public ShopSettings settings() {
        return settings;
    }

    public ShopTransactions transactions() {
        return transactions;
    }

    public boolean loaded() {
        return settings != null;
    }

    public ShopEconomy defaultEconomy() {
        return defaultEconomy;
    }

    public ShopSection section(String id) {
        return id == null ? null : sections.get(id.toLowerCase(Locale.ROOT));
    }

    public Collection<ShopSection> sections() {
        return sections.values();
    }

    void log(String line) {
        if (transactionLog != null) transactionLog.log(line);
    }

    // =============================================================
    // Access
    // =============================================================

    /** Sends a shop error with the shop's error sound. */
    public void error(Player player, Component message) {
        player.sendMessage(message);
        player.playSound(Messages.SOUND_SHOP_ERROR);
    }

    public boolean canAccess(Player player, ShopSection section) {
        return player.hasPermission(section.permission());
    }

    /** Sends the banned gamemode message and returns true if the player can't use the shop right now. */
    public boolean checkBanned(Player player) {
        if (!settings.bannedGameModes.contains(player.getGameMode())) return false;

        String mode = player.getGameMode().name().charAt(0) + player.getGameMode().name().substring(1).toLowerCase(Locale.ROOT);
        player.sendMessage(Messages.shopBannedGameMode(mode));
        player.playSound(Messages.SOUND_SHOP_ERROR);
        return true;
    }

    // =============================================================
    // Prices
    // =============================================================

    /** The highest discount in % the player has for the section (or 0). */
    public double discount(Player player, ShopSection section) {
        return settings.discountsEnabled ? best(settings.discounts, DISCOUNT_PREFIX, player, section) : 0;
    }

    /** The CyberMastery sell bonus in % for this item (0 if CyberMastery isn't running or no category boosts it). */
    public double multiplier(Player player, ShopItem item) {
        return MasteryBonus.percent(player, item.template().getType());
    }

    private static double best(Map<String, Map<String, Double>> table, String prefix, Player player, ShopSection section) {
        double best = 0;
        for (String key : List.of("all", section.id().toLowerCase(Locale.ROOT))) {
            Map<String, Double> perms = table.get(key);
            if (perms == null) continue;

            for (Map.Entry<String, Double> entry : perms.entrySet()) {
                if (entry.getValue() > best && player.hasPermission(prefix + entry.getKey())) best = entry.getValue();
            }
        }
        return Math.min(100, best);
    }

    /** What the player pays for {@code amount} items, after discounts and rounding. */
    public double buyTotal(Player player, ShopItem item, int amount) {
        double price = item.unitBuy() * amount * (1 - discount(player, item.section()) / 100D);
        return item.section().economy().round(price, true);
    }

    /** What the player gets for {@code amount} items before rounding (so /sell can add several items up first). */
    public double rawSellTotal(Player player, ShopItem item, int amount) {
        return item.unitSell() * amount * (1 + multiplier(player, item) / 100D);
    }

    public double sellTotal(Player player, ShopItem item, int amount) {
        return item.section().economy().round(rawSellTotal(player, item, amount), false);
    }

    // =============================================================
    // Items
    // =============================================================

    /** Nav bar placeholders. */
    public Map<String, String> placeholders(Player player, ShopEconomy economy, int page, int pages) {
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("%player_name%", player.getName());
        placeholders.put("%player_displayname%", PlainTextComponentSerializer.plainText().serialize(player.displayName()));
        placeholders.put("%player_balance%", economy.format(economy.balance(player)));
        placeholders.put("%player_level%", String.valueOf(player.getLevel()));
        placeholders.put("%page%", String.valueOf(page + 1));
        placeholders.put("%pages%", String.valueOf(Math.max(1, pages)));
        placeholders.putAll(MasteryBonus.placeholders(player));
        return placeholders;
    }

    /** A config menu item (fill items, buttons, section items). */
    public ItemStack menuItem(ConfigurationSection spec, Map<String, String> placeholders, Player viewer, String where) {
        return ConfigItems.menuItem(spec, placeholders, viewer, logger, where);
    }

    /** The shop item as shown in a section: its shop name plus the price/usage lore for this player. */
    public ItemStack displayItem(Player player, ShopItem item) {
        ShopEconomy economy = item.section().economy();
        double discount = discount(player, item.section());
        double multiplier = multiplier(player, item);

        Map<String, String> placeholders = new HashMap<>();
        if (item.buy() != null) {
            placeholders.put("%buyPrice%", economy.format(item.buy()));
            placeholders.put("%discountedPrice%", economy.format(economy.round(item.buy() * (1 - discount / 100D), true)));
        }
        if (item.sell() != null) {
            placeholders.put("%sellPrice%", economy.format(item.sell()));
            placeholders.put("%multipliedPrice%", economy.format(economy.round(item.sell() * (1 + multiplier / 100D), false)));
            // Mastery sell bonus, e.g. "1.15x" and "Farming"
            placeholders.put("%sellMultiplier%", MasteryBonus.multiplierText(multiplier));
            String category = MasteryBonus.category(item.template().getType());
            placeholders.put("%masteryCategory%", category == null ? "" : category);
        }
        placeholders.put("%shopsection%", item.section().id());
        placeholders.put("%itemLoc%", item.location());

        List<Component> lore = new ArrayList<>();
        for (String part : settings.loreArrangement) {
            switch (part.toLowerCase(Locale.ROOT)) {
                case "buy-prices" -> {
                    if (item.isLink()) break;
                    String state = item.buy() == null ? "undefined"
                            : item.buy() < 0 ? "disabled"
                            : discount > 0 ? "discounted" : "normal";
                    lore.addAll(Text.lines(settings.lore("buy-prices." + state), placeholders));
                }
                case "sell-prices" -> {
                    if (item.isLink()) break;
                    String state = item.sell() == null || item.isCommand() ? "undefined"
                            : item.sell() < 0 ? "disabled"
                            : multiplier > 0 ? "multiplied" : "normal";
                    lore.addAll(Text.lines(settings.lore("sell-prices." + state), placeholders));
                }
                case "decoration-lore" -> {
                    if (item.isLink()) {
                        lore.addAll(Text.lines(settings.lore("decoration-lore.view-lore"), placeholders));
                        break;
                    }
                    if (item.canBuy() || item.canSell()) {
                        lore.addAll(Text.lines(settings.lore("decoration-lore.extra-lore"), placeholders));
                        lore.addAll(Text.lines(settings.lore("decoration-lore.click-lore"), placeholders));
                    }
                }
                case "item-lore" -> lore.addAll(Text.lines(item.lore(), placeholders));
                case "admin-lore" -> {
                    if (player.hasPermission(ITEM_INDEX_PERMISSION)) {
                        lore.addAll(Text.lines(settings.lore("admin-lore.item-index"), placeholders));
                    }
                }
                default -> {
                    // Parts from other plugins (seasons, requirements) aren't supported
                }
            }
        }

        ItemStack display = item.template().clone();
        display.editMeta(meta -> {
            if (item.shopName() != null && !item.shopName().isBlank()) {
                meta.displayName(Text.parse(item.shopName()).colorIfAbsent(Messages.CUSTOM));
            } else if (!meta.hasDisplayName() && !meta.isHideTooltip()) {
                // Items without their own name show it in the shop colour instead of white
                meta.displayName(item.template().effectiveName().colorIfAbsent(Messages.CUSTOM)
                        .decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE));
            }
            meta.lore(lore);
        });
        return display;
    }

    /** The section's item for the main menu. */
    public ItemStack sectionIcon(Player player, ShopSection section) {
        ItemStack icon = menuItem(section.icon(), Map.of(), player, "sections/" + section.id() + ".item");
        if (icon != null) return icon;

        ItemStack fallback = new ItemStack(Material.CHEST);
        fallback.editMeta(meta -> meta.displayName(Text.parse("&f" + section.id())));
        return fallback;
    }

    /** The section title (or its item's name). */
    public Component sectionTitle(ShopSection section, ShopPage page) {
        if (page != null && page.title() != null && !page.title().isBlank()) return Text.parse(page.title());
        if (!section.title().isBlank()) return Text.parse(section.title());

        ConfigurationSection icon = section.icon();
        String name = icon == null ? null : icon.getString("name", icon.getString("displayname"));
        return Text.parse(name == null || name.isBlank() ? section.id() : name);
    }

    /** The item's name for messages (its own name, or the material name if use-item-name is off). */
    public Component itemName(ShopItem item) {
        ItemStack template = item.template();
        if (settings.useItemName) return template.effectiveName();
        return Component.translatable(template.getType().translationKey());
    }

    /** The item's name for the transaction log. */
    String plainName(ItemStack item) {
        if (item.getItemMeta() != null && item.getItemMeta().hasDisplayName()) {
            return PlainTextComponentSerializer.plainText().serialize(item.getItemMeta().displayName());
        }

        String[] words = item.getType().name().toLowerCase(Locale.ROOT).split("_");
        StringBuilder name = new StringBuilder();
        for (String word : words) {
            if (word.isEmpty()) continue;
            if (!name.isEmpty()) name.append(' ');
            name.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return name.toString();
    }

    // =============================================================
    // Matching sold items
    // =============================================================

    /** Whether a stack can be sold as this shop item. */
    public boolean matches(ShopItem item, ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        // A shulker box with items inside is never bought/sold as itself
        if (ShulkerItems.hasContents(stack)) return false;

        ItemStack template = item.template();
        if (stack.getType() != template.getType()) return false;
        if (!settings.matchMeta) return true;
        return stack.matchesWithoutData(template, ignoredForMatching, true);
    }

    /** The shop item this stack sells as for this player, or null. Empty shulker boxes of any colour sell as a plain one. */
    public ShopItem findSellable(Player player, ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        if (ShulkerItems.isShulker(stack)) {
            if (ShulkerItems.hasContents(stack)) return null;
            stack = ShulkerItems.asPlain(stack);
        }

        for (ShopItem item : sellIndex.getOrDefault(stack.getType(), List.of())) {
            if (matches(item, stack) && canAccess(player, item.section())) return item;
        }
        return null;
    }

    /** A shop item this stack can be bought as for this player (cheapest first), or null. Used by /worth. */
    public ShopItem findBuyable(Player player, ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;

        for (ShopItem item : buyIndex.getOrDefault(stack.getType(), List.of())) {
            if (matches(item, stack) && canAccess(player, item.section())) return item;
        }
        return null;
    }

    /** Materials of every buyable or sellable shop item (for /worth tab completion). */
    public Set<Material> shopMaterials() {
        Set<Material> materials = new HashSet<>(sellIndex.keySet());
        materials.addAll(buyIndex.keySet());
        return materials;
    }

    // =============================================================
    // Opening menus
    // =============================================================

    public void openMain(Player player) {
        if (checkBanned(player)) return;
        new MainMenu(this, player).open();
    }

    /** Opens a section page. {@code back} runs on the BACK button (null closes the menu). */
    public void openSection(Player player, ShopSection section, int page, Runnable back) {
        if (checkBanned(player)) return;

        if (!canAccess(player, section)) {
            player.sendMessage(Messages.SHOP_NO_SECTION_PERMISSION);
            player.playSound(Messages.SOUND_SHOP_ERROR);
            return;
        }
        if (section.hasCommands()) {
            runSectionCommands(player, section);
            return;
        }
        if (section.isEmpty()) {
            player.sendMessage(Messages.SHOP_SECTION_EMPTY);
            player.playSound(Messages.SOUND_SHOP_ERROR);
            return;
        }

        int clamped = Math.max(0, Math.min(page, section.pages().size() - 1));
        new SectionMenu(this, player, section, clamped, back).open();
    }

    /**
     * Runs a command section's commands. They run as the player, or as the console with a "console: " prefix.
     * %player% is the player's name.
     */
    private void runSectionCommands(Player player, ShopSection section) {
        player.closeInventory();
        for (String raw : section.commands()) {
            String command = raw.replace("%player_name%", player.getName()).replace("%player%", player.getName()).trim();

            boolean console = command.regionMatches(true, 0, "console:", 0, 8);
            if (console || command.regionMatches(true, 0, "player:", 0, 7)) {
                command = command.substring(command.indexOf(':') + 1).trim();
            }
            if (command.startsWith("/")) command = command.substring(1);

            if (console) {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
            } else {
                player.performCommand(command);
            }
        }
    }

    /** The sell/buy menu for a shop item. {@code back} runs on the back button (null closes the menu). */
    public void openItemMenu(Player player, ShopItem item, Runnable back) {
        if (checkBanned(player)) return;
        new ItemMenu(this, player, item, back).open();
    }

    /** Sections shown in the main menu for this player, by slot. */
    public Map<Integer, ShopSection> mainMenuSections(Player player, int contentSlots) {
        Map<Integer, ShopSection> result = new LinkedHashMap<>();
        for (ShopSection section : sections.values()) {
            if (section.hidden() || section.subSection()) continue;
            if (section.slot() < 0 || section.slot() >= contentSlots) continue;
            if (section.hideIfNoPerms() && !section.displayItem() && !canAccess(player, section)) continue;
            result.putIfAbsent(section.slot(), section);
        }
        return result;
    }
}
