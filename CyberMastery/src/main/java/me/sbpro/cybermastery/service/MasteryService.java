package me.sbpro.cybermastery.service;

import me.sbpro.cybermastery.CyberMastery;
import me.sbpro.cybermastery.Messages;
import me.sbpro.cybermastery.Settings;
import me.sbpro.cybermastery.bonus.SellBonus;
import me.sbpro.cybermastery.data.PlayerData;
import me.sbpro.cybermastery.data.TotalsCache;
import me.sbpro.cybermastery.event.MasteryLevelUpEvent;
import me.sbpro.cybermastery.model.Category;
import me.sbpro.cybermastery.model.Group;
import me.sbpro.cybermastery.model.LevelCurve;
import me.sbpro.cybermastery.model.MasteryType;
import me.sbpro.cybermastery.model.TypeRegistry;
import me.sbpro.cybermastery.reward.CoinRewards;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Points, levels, coins and sell bonuses. Main thread only.
 */
public final class MasteryService {

    private static final long HOUR_MILLIS = 60L * 60L * 1000L;

    private final CyberMastery plugin;

    /** Hourly placement windows: player -> type id -> {window start millis, units earned}. */
    private final Map<UUID, Map<String, long[]>> placementWindows = new HashMap<>();

    public MasteryService(CyberMastery plugin) {
        this.plugin = plugin;
    }

    private TypeRegistry registry() {
        return plugin.getRegistry();
    }

    // =============================================================
    // Earning
    // =============================================================

    /** False for spectators, creative players (if configured) and players whose data isn't loaded. */
    public boolean canEarn(Player player) {
        if (player.getGameMode() == GameMode.SPECTATOR) {
            return false;
        }
        if (player.getGameMode() == GameMode.CREATIVE && plugin.getSettings().ignoreCreative()) {
            return false;
        }
        return plugin.getDataManager().get(player.getUniqueId()) != null;
    }

    /** Gives a normal action's points (mining, killing, harvesting, catching) a number of times. */
    public void awardActions(Player player, MasteryType type, int actions) {
        if (actions > 0) {
            award(player, type, type.actionUnits() * actions);
        }
    }

    /** Adds units (quarter-points) and handles any level-up. */
    public void award(Player player, MasteryType type, long units) {
        if (units <= 0) {
            return;
        }

        PlayerData data = plugin.getDataManager().get(player.getUniqueId());
        if (data == null) {
            return;
        }

        LevelCurve curve = registry().curve(type.category());

        int oldLevel = curve.levelForUnits(data.units(type.id()));
        data.addUnits(type.id(), units);
        int newLevel = curve.levelForUnits(data.units(type.id()));

        if (newLevel > oldLevel) {
            onLevelUp(player, data, type, oldLevel, newLevel);
        }
    }

    /**
     * Units a placement of this type is worth right now, after the hourly cap.
     * Records the units against the cap, so only call it when the units will be given.
     * Returns 0 when placing gives nothing.
     */
    public long takePlacementUnits(Player player, MasteryType type) {
        Settings settings = plugin.getSettings();

        if (!settings.placementEnabled() || type.category() != Category.BLOCKS) {
            return 0;
        }

        long base = type.actionUnits() * settings.placementPercent() / 100;
        if (base <= 0) {
            return 0;
        }

        long cap = settings.hourlyCap() * LevelCurve.UNITS_PER_POINT;
        if (cap <= 0) {
            return base;
        }

        long now = System.currentTimeMillis();
        Map<String, long[]> windows = placementWindows.computeIfAbsent(player.getUniqueId(), uuid -> new HashMap<>());
        long[] window = windows.get(type.id());

        if (window == null || now - window[0] >= HOUR_MILLIS) {
            window = new long[]{now, 0};
            windows.put(type.id(), window);
        }

        long allowed = Math.min(base, cap - window[1]);
        if (allowed <= 0) {
            return 0;
        }

        window[1] += allowed;
        return allowed;
    }

    /** How much placing this type counts, in percent of a mined block (for lore). 0 if placing gives nothing. */
    public int placementPercent(MasteryType type) {
        Settings settings = plugin.getSettings();
        if (!settings.placementEnabled() || type.category() != Category.BLOCKS) {
            return 0;
        }
        return settings.placementPercent();
    }

    public void forget(UUID uuid) {
        placementWindows.remove(uuid);
    }

    private void onLevelUp(Player player, PlayerData data, MasteryType type, int oldLevel, int newLevel) {
        refreshTotals(data);

        Bukkit.getPluginManager().callEvent(new MasteryLevelUpEvent(player, type, oldLevel, newLevel));

        // Coins for every new level (also catches up on any unpaid ones of this type).
        long coins = 0;
        if (CoinRewards.available()) {
            coins = collectCoins(data, type);
            CoinRewards.give(player, coins);
        }

        // Several level-ups from one action only show the highest.
        // A new sell bonus milestone takes the action bar instead of the plain level-up.
        SellBonus.Status bonus = sellBonus(data, type.category());
        int milestonesBefore = SellBonus.milestones(bonus.levels() - (newLevel - oldLevel), bonus.maxLevels());

        if (bonus.milestones() > milestonesBefore) {
            player.sendActionBar(Messages.sellBonusActionBar(type.category(), bonus, coins));
        } else {
            player.sendActionBar(Messages.levelUpActionBar(type, newLevel, coins));
        }

        boolean maxed = newLevel >= LevelCurve.MAX_LEVEL;
        boolean milestone = newLevel / 5 > oldLevel / 5;

        if (maxed) {
            player.showTitle(Messages.maxLevelTitle(type));
            player.playSound(player.getLocation(), Messages.MAX_LEVEL_SOUND, Messages.SOUND_VOLUME, Messages.SOUND_PITCH);

            if (plugin.getSettings().broadcastMaxLevel()) {
                Bukkit.broadcast(Messages.maxLevelBroadcast(player.getName(), type));
            } else {
                player.sendMessage(Messages.maxLevelBroadcast(player.getName(), type));
            }
            return;
        }

        if (milestone) {
            player.showTitle(Messages.milestoneTitle(type, newLevel));
            player.playSound(player.getLocation(), Messages.LEVEL_UP_SOUND, Messages.SOUND_VOLUME, Messages.SOUND_PITCH);
            player.sendMessage(Messages.milestoneChat(type, newLevel, coins));
            return;
        }

        // Normal level: action bar (above) and a small sound.
        player.playSound(player.getLocation(), Messages.SMALL_LEVEL_SOUND, Messages.SOUND_VOLUME, Messages.SMALL_LEVEL_PITCH);
    }

    // =============================================================
    // Admin
    // =============================================================

    /**
     * Admin: sets a type to exactly the start of a level (no level-up feedback).
     * Coins are paid by the caller (payCoins) when the player is online; lowering a level never pays twice.
     */
    public void setLevel(PlayerData data, MasteryType type, int level) {
        int clamped = Math.max(0, Math.min(level, LevelCurve.MAX_LEVEL));
        long units = registry().curve(type.category()).totalFor(clamped) * LevelCurve.UNITS_PER_POINT;

        data.setUnits(type.id(), units);
        refreshTotals(data);
    }

    /**
     * Admin: gives whole levels through the normal path (action bar, titles, sounds, broadcast).
     * Lands exactly on the start of the new level. Returns false if the type is already max level.
     */
    public boolean giveLevels(Player player, MasteryType type, int levels) {
        PlayerData data = plugin.getDataManager().get(player.getUniqueId());
        if (data == null) {
            return false;
        }

        LevelCurve curve = registry().curve(type.category());
        long units = data.units(type.id());
        int current = curve.levelForUnits(units);

        if (current >= LevelCurve.MAX_LEVEL) {
            return false;
        }

        int target = Math.min(LevelCurve.MAX_LEVEL, current + Math.max(1, levels));
        award(player, type, curve.unitsToLevel(units, target));
        return true;
    }

    /** Admin: resets one type, or every type when type is null. */
    public void reset(PlayerData data, MasteryType type) {
        if (type == null) {
            data.resetAll();
        } else {
            data.reset(type.id());
        }
        refreshTotals(data);
    }

    // =============================================================
    // Levels
    // =============================================================

    public long units(PlayerData data, MasteryType type) {
        return data.units(type.id());
    }

    public int level(PlayerData data, MasteryType type) {
        return registry().curve(type.category()).levelForUnits(data.units(type.id()));
    }

    public long levelSum(PlayerData data, Collection<MasteryType> types) {
        long sum = 0;
        for (MasteryType type : types) {
            sum += level(data, type);
        }
        return sum;
    }

    public long levelSum(PlayerData data, Category category) {
        return levelSum(data, registry().types(category));
    }

    public long levelSum(PlayerData data, Group group) {
        return levelSum(data, group.types());
    }

    /** Every type level added up. */
    public long totalLevels(PlayerData data) {
        long total = 0;
        for (Category category : Category.values()) {
            total += levelSum(data, category);
        }
        return total;
    }

    public TotalsCache.Totals totals(PlayerData data) {
        long[] levels = new long[Category.values().length];
        long total = 0;

        for (Category category : Category.values()) {
            long sum = levelSum(data, category);
            levels[category.ordinal()] = sum;
            total += sum;
        }

        return new TotalsCache.Totals(data.name(), total, levels);
    }

    public void refreshTotals(PlayerData data) {
        plugin.getTotals().put(data.uuid(), totals(data));
    }

    // =============================================================
    // Coins (paid automatically)
    // =============================================================

    /**
     * Pays coins for every reached level of every type that hasn't been paid yet.
     * Returns the coins paid (0 when CyberCoins isn't running; those levels are paid later).
     */
    public long payCoins(Player player, PlayerData data) {
        if (!CoinRewards.available()) {
            return 0;
        }

        long coins = 0;
        for (MasteryType type : registry().allTypes()) {
            coins += collectCoins(data, type);
        }
        CoinRewards.give(player, coins);
        return coins;
    }

    /** Coins owed for one type, marking them paid. Only call when CyberCoins is running. */
    private long collectCoins(PlayerData data, MasteryType type) {
        int level = level(data, type);
        int paid = data.paidLevel(type.id());
        if (level <= paid) {
            return 0;
        }
        data.setPaidLevel(type.id(), level);
        return CoinRewards.coinsBetween(paid, level);
    }

    // =============================================================
    // Sell bonus
    // =============================================================

    public long maxLevels(Category category) {
        return (long) registry().types(category).size() * LevelCurve.MAX_LEVEL;
    }

    public SellBonus.Status sellBonus(PlayerData data, Category category) {
        return plugin.getSellBonus().status(levelSum(data, category), maxLevels(category));
    }

    /** An online player's sell bonus in % for a whole category (0 if their data isn't loaded). */
    public double sellBonusPercent(Player player, Category category) {
        PlayerData data = plugin.getDataManager().get(player.getUniqueId());
        return data == null ? 0 : sellBonus(data, category).percent();
    }

    /** The sell bonus in % an online player gets for this item (0 if it isn't boosted or their data isn't loaded). */
    public double sellBonusPercent(Player player, Material material) {
        Category category = plugin.getSellBonus().category(material);
        PlayerData data = category == null ? null : plugin.getDataManager().get(player.getUniqueId());
        return data == null ? 0 : sellBonus(data, category).percent();
    }
}
