package me.sbpro.cyberstaff.report;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Holder for every report menu.
 *
 * QUICK   - /report hopper: 4 quick reasons + "All Reasons"
 * REASONS - full reason list + Other (anvil)
 * LIST    - staff /reports list of reported players
 */
public final class ReportMenuHolder implements InventoryHolder, me.sbpro.cyberstaff.util.EscBack {

    public enum Type {
        QUICK,
        REASONS,
        LIST
    }

    // REASONS bottom row
    public static final int SLOT_BACK = 48;
    public static final int SLOT_OTHER = 50;

    // QUICK
    public static final int SLOT_ALL_REASONS = 4;

    // LIST
    public static final int PER_PAGE = 45;
    public static final int SLOT_PREVIOUS = 45;
    public static final int SLOT_NEXT = 53;

    private final Type type;
    private final UUID targetUuid;
    private final String targetName;
    private final Map<Integer, String> reasons;
    private final int page;
    private final List<UUID> players;

    private ReportMenuHolder(Type type, UUID targetUuid, String targetName,
                             Map<Integer, String> reasons, int page, List<UUID> players) {
        this.type = type;
        this.targetUuid = targetUuid;
        this.targetName = targetName;
        this.reasons = reasons;
        this.page = page;
        this.players = players;
    }

    public static ReportMenuHolder reasons(Type type, UUID targetUuid, String targetName, Map<Integer, String> reasons) {
        return new ReportMenuHolder(type, targetUuid, targetName, Map.copyOf(reasons), 0, List.of());
    }

    public static ReportMenuHolder list(int page, List<UUID> players) {
        return new ReportMenuHolder(Type.LIST, null, null, Map.of(), page, List.copyOf(players));
    }

    public Type type() {
        return type;
    }

    public UUID targetUuid() {
        return targetUuid;
    }

    public String targetName() {
        return targetName;
    }

    public String reasonAt(int slot) {
        return reasons.get(slot);
    }

    public int page() {
        return page;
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
    public Inventory getInventory() {
        return null;
    }

    /** Esc in the full reason list goes back to the quick hopper. */
    @Override
    public void onEsc(org.bukkit.entity.Player player) {
        if (type == Type.REASONS) {
            org.bukkit.plugin.java.JavaPlugin.getPlugin(me.sbpro.cyberstaff.CyberStaff.class)
                    .getReportMenus().openQuick(player, targetUuid, targetName);
        }
    }
}
