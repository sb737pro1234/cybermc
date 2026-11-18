package me.sbpro.cyberrtp.commands.rtp;

import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import me.sbpro.cyberrtp.Messages;
import me.sbpro.cyberrtp.config.RtpConfigManager;
import me.sbpro.cyberrtp.config.RtpDimension;

/** 27-slot /rtp menu: one icon per dimension (slots 11, 13, 15). */
public class RtpMenuHolder implements InventoryHolder {

    private final Inventory inventory;

    public RtpMenuHolder(RtpConfigManager config) {
        this.inventory = Bukkit.createInventory(this, 27, Messages.RTP_TITLE);
        for (RtpDimension dimension : RtpDimension.values()) {
            inventory.setItem(dimension.rtpSlot(), icon(dimension, config.settings(dimension).enabled()));
        }
    }

    private static ItemStack icon(RtpDimension dimension, boolean enabled) {
        ItemStack item = new ItemStack(dimension.icon());
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Messages.dimensionName(dimension));
        meta.lore(Messages.rtpIconLore(enabled));
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
        item.setItemMeta(meta);
        return item;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
