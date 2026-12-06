package me.sbpro.cyberchat.tags.note;

import me.sbpro.cyberchat.tags.Tag;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.user.User;
import net.luckperms.api.node.Node;
import org.bukkit.Bukkit;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** All LuckPerms access for tag notes. LuckPerms is a softdepend, so check isAvailable() first. */
public final class TagPermissions {

    private TagPermissions() {}

    public static boolean isAvailable() {
        return Bukkit.getPluginManager().isPluginEnabled("LuckPerms");
    }

    /**
     * Adds cyber.tags.&lt;id&gt; to the online player permanently and saves.
     * The future fails if the permission wasn't given.
     */
    public static CompletableFuture<Void> grant(UUID player, Tag tag) {
        LuckPerms luckPerms = LuckPermsProvider.get();
        User user = luckPerms.getUserManager().getUser(player);
        if (user == null) return failed("the LuckPerms user is not loaded");

        Node node = Node.builder(tag.permission()).value(true).build();
        if (!user.data().add(node).wasSuccessful()) return failed("the player already has the permission");

        return luckPerms.getUserManager().saveUser(user).whenComplete((ignored, error) -> {
            if (error != null) {
                user.data().remove(node);
                return;
            }
            // Tell the other servers on the network. The permission is already saved, so a failure here mustn't return the note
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
