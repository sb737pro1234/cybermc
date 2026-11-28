package me.sbpro.cyberprofiles.friends;

import me.sbpro.cyberprofiles.Messages;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class FriendsCommand implements TabExecutor {

    private static final List<String> SUBCOMMANDS = List.of("add", "accept", "deny", "remove", "list", "requests", "view", "settings");

    private final FriendActions actions;
    private final FriendManager friendManager;
    private final FriendsMenus menus;

    public FriendsCommand(FriendActions actions, FriendsMenus menus) {
        this.actions = actions;
        this.friendManager = actions.manager();
        this.menus = menus;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, String[] args) {

        if (!(sender instanceof Player player)) {
            sender.sendMessage(Messages.PLAYER_ONLY);
            return true;
        }

        if (!player.hasPermission("cyber.friends")) {
            player.sendMessage(Messages.NO_PERMISSION);
            return true;
        }

        // /friends
        if (args.length == 0) {
            menus.openMainDialog(player);
            return true;
        }

        String sub = args[0].toLowerCase();

        // /friends list
        if (sub.equals("list")) {
            menus.openList(player, FriendsListHolder.Mode.FRIENDS, 0);
            return true;
        }

        // /friends requests
        if (sub.equals("requests")) {
            menus.openList(player, FriendsListHolder.Mode.REQUESTS, 0);
            return true;
        }

        // /friends settings
        if (sub.equals("settings")) {
            menus.openSettingsDialog(player);
            return true;
        }

        // /friends view [PLAYER]  (no name: your own friends)
        if (sub.equals("view")) {
            if (args.length == 1) {
                menus.openList(player, FriendsListHolder.Mode.FRIENDS, 0);
                return true;
            }
            OfflinePlayer owner = FriendActions.findPlayer(args[1]);
            if (owner == null) {
                player.sendMessage(Messages.FRIENDS_PLAYER_NEVER_JOINED);
                return true;
            }
            menus.openView(player, owner, 0);
            return true;
        }

        // /friends add  (no name: open the player picker)
        if (sub.equals("add") && args.length == 1) {
            menus.openList(player, FriendsListHolder.Mode.ADD, 0);
            return true;
        }

        // /friends <PLAYER>  (shortcut for add)
        if (args.length == 1 && !SUBCOMMANDS.contains(sub)) {
            add(player, args[0]);
            return true;
        }

        if (args.length < 2) {
            player.sendMessage(Messages.FRIENDS_USAGE);
            return true;
        }

        switch (sub) {
            // /friends add <PLAYER>
            case "add" -> add(player, args[1]);
            // /friends accept <PLAYER>
            case "accept" -> {
                OfflinePlayer requester = findRequester(player, args[1]);
                if (requester == null) {
                    player.sendMessage(Messages.friendsNoRequest(args[1]));
                } else {
                    actions.accept(player, requester);
                }
            }
            // /friends deny <PLAYER>
            case "deny" -> {
                OfflinePlayer requester = findRequester(player, args[1]);
                if (requester == null) {
                    player.sendMessage(Messages.friendsNoRequest(args[1]));
                } else {
                    actions.deny(player, requester);
                }
            }
            // /friends remove <PLAYER>
            case "remove" -> {
                OfflinePlayer friend = findFriend(player, args[1]);
                if (friend == null) {
                    player.sendMessage(Messages.friendsNotFriends(args[1]));
                } else {
                    actions.remove(player, friend);
                }
            }
            default -> player.sendMessage(Messages.FRIENDS_USAGE);
        }

        return true;
    }

    private void add(Player player, String targetName) {

        Player target = Bukkit.getPlayerExact(targetName);

        if (target == null) {
            player.sendMessage(Messages.FRIENDS_PLAYER_NOT_ONLINE);
            return;
        }

        actions.sendRequest(player, target);
    }

    // ------------------------------------------------------------------
    // Lookups (by name, among the player's requests / friends only)
    // ------------------------------------------------------------------

    private OfflinePlayer findRequester(Player player, String name) {
        for (UUID uuid : friendManager.getIncomingRequests(player.getUniqueId())) {
            OfflinePlayer requester = Bukkit.getOfflinePlayer(uuid);
            if (name.equalsIgnoreCase(requester.getName())) {
                return requester;
            }
        }
        return null;
    }

    private OfflinePlayer findFriend(Player player, String name) {
        for (UUID uuid : friendManager.getFriends(player.getUniqueId())) {
            OfflinePlayer friend = Bukkit.getOfflinePlayer(uuid);
            if (name.equalsIgnoreCase(friend.getName())) {
                return friend;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------
    // Tab completion
    // ------------------------------------------------------------------

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, String[] args) {

        if (!(sender instanceof Player player)) {
            return List.of();
        }

        List<String> options = new ArrayList<>();

        if (args.length == 1) {
            options.addAll(SUBCOMMANDS);
            for (Player online : Bukkit.getOnlinePlayers()) {
                if (!online.equals(player)) {
                    options.add(online.getName());
                }
            }
        } else if (args.length == 2) {
            switch (args[0].toLowerCase()) {
                case "add" -> {
                    for (Player online : Bukkit.getOnlinePlayers()) {
                        if (!online.equals(player)
                                && !friendManager.areFriends(player.getUniqueId(), online.getUniqueId())) {
                            options.add(online.getName());
                        }
                    }
                }
                case "accept", "deny" -> {
                    for (UUID uuid : friendManager.getIncomingRequests(player.getUniqueId())) {
                        String name = Bukkit.getOfflinePlayer(uuid).getName();
                        if (name != null) options.add(name);
                    }
                }
                case "remove" -> {
                    for (UUID uuid : friendManager.getFriends(player.getUniqueId())) {
                        String name = Bukkit.getOfflinePlayer(uuid).getName();
                        if (name != null) options.add(name);
                    }
                }
                case "view" -> {
                    for (Player online : Bukkit.getOnlinePlayers()) {
                        options.add(online.getName());
                    }
                }
                default -> {
                }
            }
        }

        String typed = args[args.length - 1].toLowerCase();
        options.removeIf(option -> !option.toLowerCase().startsWith(typed));
        return options;
    }
}
