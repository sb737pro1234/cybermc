package me.sbpro.cyberserverutils.lostitems;

import java.util.UUID;

import org.bukkit.inventory.ItemStack;

/** An item removed by an entity clear. droppedBy is null when nobody is known to have dropped it. */
public record LostItem(
        ItemStack item,
        UUID droppedBy,
        boolean death,
        String world,
        int x,
        int y,
        int z,
        long clearedAt
) {}
