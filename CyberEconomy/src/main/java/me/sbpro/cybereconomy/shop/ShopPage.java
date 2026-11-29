package me.sbpro.cybereconomy.shop;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** One page of a shop section. */
public final class ShopPage {

    private final String key;
    private final int configRows;
    private final String title;
    private final List<ShopItem> items = new ArrayList<>();
    private final Map<Integer, ShopItem> bySlot = new HashMap<>();
    private int rows;

    ShopPage(String key, int configRows, String title) {
        this.key = key;
        this.configRows = configRows;
        this.title = title;
    }

    public String key() {
        return key;
    }

    /** 'gui-rows' from the config, or 0 for a size based on the items */
    int configRows() {
        return configRows;
    }

    /** The page's own title, or null to use the section title */
    public String title() {
        return title;
    }

    List<ShopItem> items() {
        return items;
    }

    public Map<Integer, ShopItem> bySlot() {
        return bySlot;
    }

    /** Total rows including the navigation bar */
    public int rows() {
        return rows;
    }

    void rows(int rows) {
        this.rows = rows;
    }
}
