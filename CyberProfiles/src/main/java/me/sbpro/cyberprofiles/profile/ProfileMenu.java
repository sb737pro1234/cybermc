package me.sbpro.cyberprofiles.profile;

import me.sbpro.cyberprofiles.Messages;
import me.sbpro.cyberprofiles.friends.FriendActions;
import me.sbpro.cyberprofiles.friends.FriendManager;
import me.sbpro.cyberprofiles.friends.FriendsMenus;
import me.sbpro.cyberprofiles.stats.StatisticsFormatter;
import me.sbpro.cyberprofiles.stats.StatisticsMenu;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.Statistic;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;

/**
 * /profile [PLAYER]: a 27-slot inventory.
 *   11 = Statistics (online only)   13 = their head (brief overview)   15 = Friends
 */
public final class ProfileMenu {

    private static final int SIZE = 27;
    private static final int STATS_SLOT = 11;
    private static final int HEAD_SLOT = 13;
    private static final int FRIENDS_SLOT = 15;

    private final FriendManager friendManager;
    private final FriendsMenus friendsMenus;

    public ProfileMenu(FriendManager friendManager, FriendsMenus friendsMenus) {
        this.friendManager = friendManager;
        this.friendsMenus = friendsMenus;
    }

    public void open(Player viewer, OfflinePlayer target) {

        String name = FriendActions.nameOf(target);
        boolean own = viewer.getUniqueId().equals(target.getUniqueId());
        int friends = friendManager.getFriends(target.getUniqueId()).size();

        ProfileHolder holder = new ProfileHolder();
        Inventory inventory = Bukkit.createInventory(holder, SIZE, Messages.profileTitle(own, name));
        holder.setInventory(inventory);

        // Head
        inventory.setItem(HEAD_SLOT, headItem(target, friends));

        // Statistics (the stats menu needs them online)
        if (target.isOnline()) {
            inventory.setItem(STATS_SLOT, item(Material.BOOK, Messages.PROFILE_STATS_BUTTON,
                    List.of(Messages.profileStatsHint(own, name))));
        } else {
            inventory.setItem(STATS_SLOT, item(Material.BOOK, Messages.PROFILE_STATS_BUTTON_OFFLINE,
                    List.of(Messages.PROFILE_STATS_OFFLINE_HINT)));
        }
        holder.onClick(STATS_SLOT, player -> {
            Player now = target.getPlayer();
            if (now == null) {
                player.sendMessage(Messages.PROFILE_STATS_OFFLINE);
                return;
            }
            // Back in the stats menu returns here.
            StatisticsMenu.open(player, now, clicked -> open(clicked, target));
        });

        // Friends
        inventory.setItem(FRIENDS_SLOT, item(Material.NAME_TAG, Messages.PROFILE_FRIENDS_BUTTON,
                List.of(Messages.profileFriendsHint(own, name, friends))));
        holder.onClick(FRIENDS_SLOT, player -> friendsMenus.openView(player, target, 0));

        viewer.openInventory(inventory);
    }

    /** A brief overview only; the full numbers are in /stats. */
    private ItemStack headItem(OfflinePlayer target, int friends) {

        boolean online = target.isOnline();
        List<Component> lore = new ArrayList<>();

        lore.add(Messages.profileLine("Status", Messages.profileStatus(online)));
        if (online) {
            // LuckPerms only has the user loaded while they're online.
            lore.add(Messages.profileLine("Rank", StatisticsMenu.getPrefixComponent(target)));
        }
        lore.add(Messages.profileLine("Balance", Messages.profileValue(StatisticsMenu.getBalance(target))));
        lore.add(Messages.profileLine("Playtime", Messages.profileValue(playtime(target))));
        lore.add(Messages.profileLine("Friends", Messages.profileValue(String.valueOf(friends))));
        if (!online && target.getLastSeen() > 0) {
            lore.add(Messages.profileLine("Last Seen", Messages.profileValue(
                    StatisticsFormatter.formatDate(target.getLastSeen()))));
        }

        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        if (head.getItemMeta() instanceof SkullMeta meta) {
            meta.setOwningPlayer(target);
            head.setItemMeta(meta);
        }
        return applyDisplay(head, Messages.profileHeadName(FriendActions.nameOf(target)), lore);
    }

    private static String playtime(OfflinePlayer target) {
        try {
            return StatisticsFormatter.formatPlaytime(target.getStatistic(Statistic.PLAY_ONE_MINUTE));
        } catch (Exception ex) {
            return "Unknown";
        }
    }

    private static ItemStack item(Material material, Component name, List<Component> lore) {
        return applyDisplay(new ItemStack(material), name, lore);
    }

    private static ItemStack applyDisplay(ItemStack item, Component name, List<Component> lore) {
        ItemMeta meta = item.getItemMeta();
        meta.displayName(name.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE));
        List<Component> lines = new ArrayList<>();
        for (Component line : lore) {
            lines.add(line.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE));
        }
        meta.lore(lines);
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
        item.setItemMeta(meta);
        return item;
    }
}
