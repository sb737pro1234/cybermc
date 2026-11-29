package me.sbpro.cybereconomy.shop;

import java.util.List;

import org.bukkit.inventory.ItemStack;

/**
 * One item in a shop page.
 * Prices are for {@code stackSize} items: null = not set, negative = disabled.
 */
public final class ShopItem {

    private final ShopSection section;
    private final int pageIndex;
    private final String pageKey;
    private final String key;
    private final int configSlot;

    private final ItemStack template;
    private final String shopName;
    private final List<String> lore;
    private final Double buy;
    private final Double sell;
    private final List<String> commands;
    private final String linkedSection;

    private int slot = -1;

    ShopItem(ShopSection section, int pageIndex, String pageKey, String key, int configSlot, ItemStack template,
             String shopName, List<String> lore, Double buy, Double sell, List<String> commands, String linkedSection) {
        this.section = section;
        this.pageIndex = pageIndex;
        this.pageKey = pageKey;
        this.key = key;
        this.configSlot = configSlot;
        this.template = template;
        this.shopName = shopName;
        this.lore = List.copyOf(lore);
        this.buy = buy;
        this.sell = sell;
        this.commands = List.copyOf(commands);
        this.linkedSection = linkedSection;
    }

    public ShopSection section() {
        return section;
    }

    public int pageIndex() {
        return pageIndex;
    }

    /** "page1.items.diamond", shown in the admin lore */
    public String location() {
        return pageKey + ".items." + key;
    }

    /** The 'slot' from the config (0-based), or -1 */
    int configSlot() {
        return configSlot;
    }

    /** The slot in its page (0-based), set when the page is laid out. */
    public int slot() {
        return slot;
    }

    void slot(int slot) {
        this.slot = slot;
    }

    /** The item players get (amount = stack size). Never change it, clone it. */
    public ItemStack template() {
        return template;
    }

    public int stackSize() {
        return Math.max(1, template.getAmount());
    }

    /** The 'name' shown in the shop only, or null */
    public String shopName() {
        return shopName;
    }

    /** The 'lore' of the shop item */
    public List<String> lore() {
        return lore;
    }

    public Double buy() {
        return buy;
    }

    public Double sell() {
        return sell;
    }

    public List<String> commands() {
        return commands;
    }

    /** The section this item opens, or null */
    public String linkedSection() {
        return linkedSection;
    }

    public boolean isLink() {
        return linkedSection != null;
    }

    public boolean isCommand() {
        return !commands.isEmpty();
    }

    public boolean canBuy() {
        return !isLink() && buy != null && buy >= 0;
    }

    public boolean canSell() {
        return !isLink() && !isCommand() && sell != null && sell >= 0;
    }

    /** Price of one item (prices are set per stack size). */
    public double unitBuy() {
        return buy == null ? 0 : buy / stackSize();
    }

    public double unitSell() {
        return sell == null ? 0 : sell / stackSize();
    }
}
