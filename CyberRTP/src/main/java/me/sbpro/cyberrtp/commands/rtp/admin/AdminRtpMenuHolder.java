package me.sbpro.cyberrtp.commands.rtp.admin;

import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import me.sbpro.cyberrtp.Messages;
import me.sbpro.cyberrtp.config.AdminSetting;
import me.sbpro.cyberrtp.config.DimensionSettings;
import me.sbpro.cyberrtp.config.RtpConfigManager;
import me.sbpro.cyberrtp.config.RtpDimension;

/**
 * 27-slot /rtp admin menu, one row per dimension:
 * slot 0 = dimension info, slots 1-6 = the {@link AdminSetting}s, slot 8 = enable/disable toggle.
 */
public class AdminRtpMenuHolder implements InventoryHolder {

    public static final int TOGGLE_COLUMN = 8;

    private final Inventory inventory;

    public AdminRtpMenuHolder(RtpConfigManager config) {
        this.inventory = Bukkit.createInventory(this, 27, Messages.ADMIN_TITLE);

        RtpDimension[] dimensions = RtpDimension.values();
        AdminSetting[] adminSettings = AdminSetting.values();
        for (int row = 0; row < dimensions.length; row++) {
            RtpDimension dimension = dimensions[row];
            DimensionSettings settings = config.settings(dimension);
            int base = row * 9;

            inventory.setItem(base, dimensionIcon(dimension, settings));
            for (int i = 0; i < adminSettings.length; i++) {
                inventory.setItem(base + 1 + i, settingIcon(dimension, settings, adminSettings[i]));
            }
            inventory.setItem(base + TOGGLE_COLUMN, toggleIcon(dimension, settings));
        }
    }

    /** Dimension for a top-inventory slot, or null if outside the rows. */
    public static RtpDimension dimensionAt(int slot) {
        RtpDimension[] dimensions = RtpDimension.values();
        int row = slot / 9;
        return slot >= 0 && row < dimensions.length ? dimensions[row] : null;
    }

    /** Setting for a top-inventory slot, or null if not a setting column. */
    public static AdminSetting settingAt(int slot) {
        int column = slot % 9;
        return column >= 1 && column <= AdminSetting.values().length ? AdminSetting.values()[column - 1] : null;
    }

    private static ItemStack dimensionIcon(RtpDimension dimension, DimensionSettings settings) {
        ItemStack item = new ItemStack(dimension.icon());
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Messages.dimensionName(dimension));
        meta.lore(Messages.adminDimensionLore(settings.worldName(), settings.enabled()));
        return finish(item, meta);
    }

    private static ItemStack settingIcon(RtpDimension dimension, DimensionSettings settings, AdminSetting setting) {
        ItemStack item = new ItemStack(setting.icon());
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Messages.settingName(setting));
        meta.lore(Messages.settingLore(dimension, settings.value(setting)));
        return finish(item, meta);
    }

    private static ItemStack toggleIcon(RtpDimension dimension, DimensionSettings settings) {
        ItemStack item = new ItemStack(settings.enabled() ? Messages.ENABLED_MATERIAL : Messages.DISABLED_MATERIAL);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Messages.toggleName(settings.enabled()));
        meta.lore(Messages.toggleLore(dimension));
        return finish(item, meta);
    }

    private static ItemStack finish(ItemStack item, ItemMeta meta) {
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
        item.setItemMeta(meta);
        return item;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
