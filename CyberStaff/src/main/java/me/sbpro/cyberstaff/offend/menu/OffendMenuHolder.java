package me.sbpro.cyberstaff.offend.menu;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.List;
import java.util.UUID;

/**
 * Every /offend inventory menu.
 *
 *   PLAYERS: online players (45 per page) + anvil for an offline name
 *   REASONS: configured reasons for one target (45 per page) + anvil for a custom reason
 *   TIERS:   which tier a custom reason belongs to
 *
 * Bottom row: 45 previous, 48 back, 49 anvil, 53 next.
 */
public final class OffendMenuHolder implements InventoryHolder, me.sbpro.cyberstaff.util.EscBack {

    public static final int PER_PAGE = 45;
    public static final int SLOT_PREVIOUS = 45;
    public static final int SLOT_BACK = 48;
    public static final int SLOT_ANVIL = 49;
    public static final int SLOT_NEXT = 53;

    public enum Type {
        PLAYERS, REASONS, TIERS
    }

    private final Type type;
    private final int page;
    private final List<String> entries;
    private final UUID targetUuid;
    private final String targetName;
    private final String customReason;
    private Inventory inventory;

    /**
     * @param entries      what each slot holds: player UUIDs (PLAYERS), reason ids (REASONS) or tier ids (TIERS)
     * @param customReason the typed reason (TIERS only)
     */
    public OffendMenuHolder(Type type, int page, List<String> entries, UUID targetUuid, String targetName,
                            String customReason) {
        this.type = type;
        this.page = page;
        this.entries = entries;
        this.targetUuid = targetUuid;
        this.targetName = targetName;
        this.customReason = customReason;
    }

    public Type type() {
        return type;
    }

    public int page() {
        return page;
    }

    public int lastPage() {
        return Math.max(0, (entries.size() - 1) / PER_PAGE);
    }

    public String entryAt(int slot) {
        int index = page * PER_PAGE + slot;
        return slot >= 0 && slot < PER_PAGE && index < entries.size() ? entries.get(index) : null;
    }

    public UUID targetUuid() {
        return targetUuid;
    }

    public String targetName() {
        return targetName;
    }

    public String customReason() {
        return customReason;
    }

    void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    /** Where Back/Esc goes from the reasons (and tiers) menu; null = the player picker. */
    private Runnable back;

    public OffendMenuHolder back(Runnable back) {
        this.back = back;
        return this;
    }

    public Runnable back() {
        return back;
    }

    /** Esc: same as the Back button (the player picker has none, so it just closes). */
    @Override
    public void onEsc(org.bukkit.entity.Player player) {
        OffendMenus menus = org.bukkit.plugin.java.JavaPlugin.getPlugin(me.sbpro.cyberstaff.CyberStaff.class).getOffendMenus();
        switch (type) {
            case REASONS -> {
                if (back != null) {
                    back.run();
                } else {
                    menus.openPlayers(player, 0);
                }
            }
            case TIERS -> menus.openReasons(player, targetUuid, targetName, 0, back);
            case PLAYERS -> {
            }
        }
    }
}
