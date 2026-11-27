package me.sbpro.cybersurvival.commands.ranks;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import org.bukkit.Bukkit;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.model.user.User;
import net.luckperms.api.node.types.InheritanceNode;

/** All LuckPerms access for rank notes. LuckPerms is a softdepend, so check isAvailable() first. */
public final class RankGroups {

    private RankGroups() {}

    public static boolean isAvailable() {
        return Bukkit.getPluginManager().isPluginEnabled("LuckPerms");
    }

    public static boolean groupExists(Rank rank) {
        return LuckPermsProvider.get().getGroupManager().getGroup(rank.group()) != null;
    }

    /** Whether the online player already has this rank or a higher one (directly or inherited). */
    public static boolean hasAtLeast(UUID player, Rank rank) {
        User user = LuckPermsProvider.get().getUserManager().getUser(player);
        if (user == null) return false;

        Set<String> groups = user.getInheritedGroups(user.getQueryOptions()).stream()
                .map(Group::getName)
                .collect(Collectors.toSet());
        return Ranks.atLeast(rank).stream().anyMatch(other -> groups.contains(other.group()));
    }

    /**
     * Adds the rank's group to the online player permanently (other groups, e.g. staff, are kept) and saves.
     * The future fails if the rank wasn't given.
     */
    public static CompletableFuture<Void> grant(UUID player, Rank rank) {
        LuckPerms luckPerms = LuckPermsProvider.get();
        User user = luckPerms.getUserManager().getUser(player);
        if (user == null) return failed("the LuckPerms user is not loaded");

        InheritanceNode node = InheritanceNode.builder(rank.group()).build();
        if (!user.data().add(node).wasSuccessful()) return failed("the player already has the group");

        return luckPerms.getUserManager().saveUser(user).whenComplete((ignored, error) -> {
            if (error != null) {
                user.data().remove(node);
                return;
            }
            // Tell the other servers on the network. The rank is already saved, so a failure here mustn't return the note
            try {
                luckPerms.getMessagingService().ifPresent(service -> service.pushUserUpdate(user));
            } catch (RuntimeException exception) {
                Bukkit.getLogger().warning("Could not push a LuckPerms update for " + player + ": " + exception.getMessage());
            }
        });
    }

    private static CompletableFuture<Void> failed(String reason) {
        return CompletableFuture.failedFuture(new IllegalStateException(reason));
    }
}
