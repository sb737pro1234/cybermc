package me.sbpro.cyberprofiles.friends;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * A page of player heads: your friends, online players to add, incoming requests,
 * or someone else's friends (VIEW, with owner set).
 * Heads fill slots 0-44; 45 = previous page, 49 = back, 53 = next page.
 */
public final class FriendsListHolder implements InventoryHolder {

    public enum Mode { FRIENDS, ADD, REQUESTS, VIEW }

    public static final int PER_PAGE = 45;
    public static final int SLOT_PREVIOUS = 45;
    public static final int SLOT_BACK = 49;
    public static final int SLOT_NEXT = 53;

    private final Mode mode;
    private final int page;
    private final List<UUID> players;
    private final UUID owner;
    private Inventory inventory;

    public FriendsListHolder(Mode mode, int page, List<UUID> players, @Nullable UUID owner) {
        this.mode = mode;
        this.page = page;
        this.players = List.copyOf(players);
        this.owner = owner;
    }

    void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    public Mode mode() {
        return mode;
    }

    public int page() {
        return page;
    }

    /** VIEW: whose friends are shown. FRIENDS: set when opened from your own /profile. Back goes to this profile. */
    public @Nullable UUID owner() {
        return owner;
    }

    public int lastPage() {
        return Math.max(0, (players.size() - 1) / PER_PAGE);
    }

    public UUID playerAt(int slot) {
        if (slot < 0 || slot >= PER_PAGE) {
            return null;
        }
        int index = page * PER_PAGE + slot;
        return index < players.size() ? players.get(index) : null;
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
