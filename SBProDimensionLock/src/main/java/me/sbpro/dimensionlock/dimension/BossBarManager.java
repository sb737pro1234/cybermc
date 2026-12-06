package me.sbpro.dimensionlock.dimension;

import java.util.EnumMap;
import java.util.Map;

import net.kyori.adventure.bossbar.BossBar;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import me.sbpro.dimensionlock.Messages;
import me.sbpro.dimensionlock.SBProDimensionLock;

/** One bossbar per locked dimension, shown to everyone while bossbars are on. */
public final class BossBarManager {

    private final SBProDimensionLock plugin;
    private final Map<Dimension, BossBar> bars = new EnumMap<>(Dimension.class);

    public BossBarManager(SBProDimensionLock plugin) {
        this.plugin = plugin;
        for (Dimension dimension : Dimension.values()) {
            bars.put(dimension, BossBar.bossBar(Messages.bossBar(dimension, null), 1F, dimension.barColor(), BossBar.Overlay.PROGRESS));
        }
        update();
    }

    private boolean visible(Dimension dimension) {
        return plugin.dimensions().bossBarsEnabled() && plugin.dimensions().isLocked(dimension);
    }

    /** Text and progress (timers count down). Called every second. */
    public void update() {
        DimensionManager dimensions = plugin.dimensions();
        for (Dimension dimension : Dimension.values()) {
            BossBar bar = bars.get(dimension);
            bar.name(Messages.bossBar(dimension, dimensions.unlockAt(dimension)));
            bar.progress(dimensions.timerProgress(dimension));
        }
    }

    /** Shows/hides the bars for everyone after a lock, unlock or bossbar toggle. */
    public void refreshViewers() {
        update();
        for (Player player : Bukkit.getOnlinePlayers()) {
            show(player);
        }
    }

    /** Shows this player the bars they should see (on join). */
    public void show(Player player) {
        for (Dimension dimension : Dimension.values()) {
            if (visible(dimension)) {
                player.showBossBar(bars.get(dimension));
            } else {
                player.hideBossBar(bars.get(dimension));
            }
        }
    }

    public void hideAll() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            bars.values().forEach(player::hideBossBar);
        }
    }
}
