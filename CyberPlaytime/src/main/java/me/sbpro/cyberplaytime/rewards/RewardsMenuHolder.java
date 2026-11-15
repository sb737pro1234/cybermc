package me.sbpro.cyberplaytime.rewards;

import java.util.List;

import net.kyori.adventure.text.Component;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import me.sbpro.cyberplaytime.Messages;
import me.sbpro.cyberplaytime.Rewards;

/**
 * The /playtime rewards menu. Each milestone shows its state:
 * lime dye (glowing) = claimable, gray dye = claimed, red dye = locked.
 */
public final class RewardsMenuHolder implements InventoryHolder {

    private final RewardClaimer claimer;
    private final ClaimManager claims;
    private final Player player;
    private final Inventory inventory;

    public RewardsMenuHolder(RewardClaimer claimer, ClaimManager claims, Player player) {
        this.claimer = claimer;
        this.claims = claims;
        this.player = player;
        this.inventory = Bukkit.createInventory(this, Rewards.MENU_SIZE, Messages.REWARDS_TITLE);
        render();
    }

    /** Redraws every icon (after a claim, and every Rewards.CHECK_INTERVAL while open). */
    public void render() {
        long playtime = RewardClaimer.playtimeTicks(player);

        for (Milestone milestone : Rewards.MILESTONES) {
            if (milestone.slot() < 0 || milestone.slot() >= inventory.getSize()) continue;
            inventory.setItem(milestone.slot(), icon(milestone, playtime));
        }

        inventory.setItem(Rewards.INFO_SLOT, infoHead(playtime));
    }

    private ItemStack icon(Milestone milestone, long playtime) {
        return switch (claimer.state(player, milestone)) {
            case CLAIMABLE -> item(Messages.CLAIMABLE_MATERIAL, true,
                    Messages.milestoneName(milestone), Messages.milestoneLoreClaimable(milestone));
            case CLAIMED -> item(Messages.CLAIMED_MATERIAL, false,
                    Messages.milestoneName(milestone), Messages.milestoneLoreClaimed(milestone));
            case LOCKED -> item(Messages.LOCKED_MATERIAL, false,
                    Messages.milestoneName(milestone), Messages.milestoneLoreLocked(milestone, playtime));
        };
    }

    private ItemStack infoHead(long playtime) {
        ItemStack item = new ItemStack(Material.PLAYER_HEAD);
        item.editMeta(SkullMeta.class, meta -> {
            meta.setOwningPlayer(player);
            meta.displayName(Messages.YOUR_PLAYTIME_NAME);
            meta.lore(Messages.rewardsInfoLore(playtime, claims.claimedCount(player.getUniqueId()), Rewards.MILESTONES.size()));
        });
        return item;
    }

    private static ItemStack item(Material material, boolean glint, Component name, List<Component> lore) {
        ItemStack item = new ItemStack(material);
        item.editMeta(meta -> {
            meta.displayName(name);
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
