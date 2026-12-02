package me.sbpro.cybereconomy.shop;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.bukkit.configuration.ConfigurationSection;

import me.sbpro.cybereconomy.shop.config.NavBar;
import me.sbpro.cybereconomy.shop.economy.ShopEconomy;

/** A shop section: /sections/<id>.yml plus the pages of /shops/<id>.yml */
public final class ShopSection {

    public static final String PERMISSION_PREFIX = "cyber.shop.section.";

    private final String id;
    private final ConfigurationSection config;
    private final int slot;
    private final String title;
    private final boolean hidden;
    private final boolean subSection;
    private final boolean displayItem;
    private final boolean hideIfNoPerms;
    private final ConfigurationSection fillItem;
    private final List<String> itemLayout;
    private final List<String> commands;
    private final NavBar navBar;
    private final ShopEconomy economy;
    private final List<ShopPage> pages = new ArrayList<>();

    ShopSection(String id, ConfigurationSection config, NavBar navBar, ShopEconomy economy) {
        this.id = id;
        this.config = config;
        this.slot = config.contains("slot") ? config.getInt("slot") - 1 : -1;
        this.title = config.getString("title", "");
        this.hidden = config.getBoolean("hidden");
        this.subSection = config.getBoolean("sub-section");
        this.displayItem = config.getBoolean("display-item");
        this.hideIfNoPerms = config.getBoolean("hide-if-no-perms");
        this.fillItem = config.getConfigurationSection("fill-item");
        this.itemLayout = config.getStringList("item-layout");
        this.commands = config.getStringList("commands");
        this.navBar = navBar;
        this.economy = economy;
    }

    public String id() {
        return id;
    }

    public String permission() {
        return PERMISSION_PREFIX + id.toLowerCase(Locale.ROOT);
    }

    /** Slot in the main menu (0-based), or -1 */
    public int slot() {
        return slot;
    }

    /** The section title, or "" to use the section item's name */
    public String title() {
        return title;
    }

    /** The 'item' shown for this section in the main menu */
    public ConfigurationSection icon() {
        return config.getConfigurationSection("item");
    }

    /** Hidden sections are left out of the main menu (still open with /shop <section>). */
    public boolean hidden() {
        return hidden;
    }

    /** Sub sections are only opened from items in other sections. */
    public boolean subSection() {
        return subSection;
    }

    /** Display items only decorate the main menu. */
    public boolean displayItem() {
        return displayItem;
    }

    public boolean hideIfNoPerms() {
        return hideIfNoPerms;
    }

    public ConfigurationSection fillItem() {
        return fillItem;
    }

    /** The 'item-layout' rows (1 = slot for an item), or empty */
    public List<String> itemLayout() {
        return itemLayout;
    }

    /**
     * Commands run when the section is opened, instead of opening it (e.g. a link to /coinshop).
     * Run by the player, or by the console with a "console: " prefix.
     */
    public List<String> commands() {
        return commands;
    }

    public boolean hasCommands() {
        return !commands.isEmpty();
    }

    public NavBar navBar() {
        return navBar;
    }

    public ShopEconomy economy() {
        return economy;
    }

    public List<ShopPage> pages() {
        return pages;
    }

    public boolean isEmpty() {
        return pages.stream().allMatch(page -> page.bySlot().isEmpty());
    }
}
