package me.sbpro.cyberrewards.dailylogin;

import java.util.List;

import net.kyori.adventure.text.Component;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import me.sbpro.cyberrewards.Messages;

/**
 * The /dailylogin calendar: 4 rows of 7 days (like weeks), rewards only.
 * Chest minecart (glowing) = claimable, minecart = claimed, furnace minecart = locked, hopper minecart = missed.
 */
public final class DailyLoginMenuHolder implements InventoryHolder {

    public static final int ROWS = 4;
    public static final int DAYS_PER_ROW = 7;
    public static final int MAX_DAYS = ROWS * DAYS_PER_ROW;

    private final DailyLoginClaimer claimer;
    private final DailyLoginManager login;
    private final DailyRewardManager rewards;
    private final Player player;
    private final Inventory inventory;

    public DailyLoginMenuHolder(DailyLoginClaimer claimer, DailyLoginManager login, DailyRewardManager rewards, Player player) {
        this.claimer = claimer;
        this.login = login;
        this.rewards = rewards;
        this.player = player;
        this.inventory = Bukkit.createInventory(this, ROWS * 9, Messages.DAILYLOGIN_TITLE);
        render();
    }

    /** Slot for a day: row = week, columns 1-7. */
    public static int slot(int day) {
        int index = day - 1;
        return (index / DAYS_PER_ROW) * 9 + 1 + index % DAYS_PER_ROW;
    }

    /** Day in a slot, or -1 if the slot isn't a calendar day. */
    public static int day(int slot, int dayCount) {
        int row = slot / 9;
        int column = slot % 9;
        if (row >= ROWS || column < 1 || column > DAYS_PER_ROW) return -1;

        int day = row * DAYS_PER_ROW + column;
        return day <= dayCount ? day : -1;
    }

    /** Redraws every icon (after a claim, and when the day changes while open). */
    public void render() {
        inventory.clear();

        for (DailyReward reward : rewards.all()) {
            inventory.setItem(slot(reward.day()), icon(reward));
        }
    }

    private ItemStack icon(DailyReward reward) {
        int day = reward.day();
        String name = reward.displayName();

        return switch (claimer.state(player, day)) {
            case CLAIMABLE -> item(Messages.CLAIMABLE_MATERIAL, true, day, Messages.dayLoreClaimable(name));
            case CLAIMED -> item(Messages.CLAIMED_MATERIAL, false, day, Messages.dayLoreClaimed(name));
            case LOCKED -> item(Messages.LOCKED_MATERIAL, false, day, Messages.dayLoreLocked(name, day - login.currentDay()));
            case MISSED -> item(Messages.MISSED_MATERIAL, false, day, Messages.dayLoreMissed(name));
        };
    }

    private static ItemStack item(Material material, boolean glint, int day, List<Component> lore) {
        ItemStack item = new ItemStack(material);
        item.editMeta(meta -> {
            meta.displayName(Messages.dayName(day));
            meta.lore(lore);
            if (glint) meta.setEnchantmentGlintOverride(true);
        });
        return item;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
