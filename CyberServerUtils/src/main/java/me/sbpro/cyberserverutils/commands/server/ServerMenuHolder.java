package me.sbpro.cyberserverutils.commands.server;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.kyori.adventure.text.Component;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import me.sbpro.cyberserverutils.Messages;

/** The 45-slot /server menu (a copy of CyberHub's server selector, with Hub sending you to the lobby). */
public final class ServerMenuHolder implements InventoryHolder {

    private static final int SIZE = 45;

    /**
     * What a menu slot does when clicked.
     * @param server proxy server to send the player to, or null for none
     * @param displayName name shown in the "Sending you to..." message
     */
    public record Entry(String server, String displayName) {}

    private final Inventory inventory;
    private final Map<Integer, Entry> entries = new HashMap<>();

    public ServerMenuHolder() {
        this.inventory = Bukkit.createInventory(this, SIZE, Messages.SERVER_MENU_TITLE);

        add(11, Material.OAK_SAPLING, Messages.SERVER_MENU_SURVIVAL_NAME, Messages.SERVER_MENU_SURVIVAL_LORE,
                new Entry("survival", "Survival"));

        add(15, Material.COMPASS, Messages.SERVER_MENU_HUB_NAME, Messages.SERVER_MENU_HUB_LORE,
                new Entry("hub", "Hub"));

        add(29, Material.BARRIER, Messages.SERVER_MENU_UNAVAILABLE_NAME, List.of(), new Entry(null, null));

        add(33, Material.BARRIER, Messages.SERVER_MENU_UNAVAILABLE_NAME, List.of(), new Entry(null, null));
    }

    private void add(int slot, Material material, Component name, List<Component> lore, Entry entry) {
        ItemStack item = new ItemStack(material);

        item.editMeta(meta -> {
            meta.displayName(name);
            if (!lore.isEmpty()) meta.lore(lore);
        });

        inventory.setItem(slot, item);
        entries.put(slot, entry);
    }

    public Entry entry(int slot) {
        return entries.get(slot);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
