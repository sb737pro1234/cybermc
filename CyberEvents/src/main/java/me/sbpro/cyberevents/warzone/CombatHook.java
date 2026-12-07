package me.sbpro.cyberevents.warzone;

import java.lang.reflect.Method;
import java.util.logging.Level;

import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import me.sbpro.cyberevents.CyberEvents;
import me.sbpro.cyberevents.Permissions;

/**
 * Asks CyberCombat whether a player is combat-tagged. CyberCombat isn't published as a Maven artifact, so this
 * goes through reflection: CyberCombat#getCombatManager().isInCombat(Player).
 */
public final class CombatHook {

    private final CyberEvents plugin;

    private Plugin combatPlugin;
    private Object manager;
    private Method isInCombat;
    private boolean failed;

    public CombatHook(CyberEvents plugin) {
        this.plugin = plugin;
    }

    public boolean isAvailable() {
        return resolve();
    }

    /** In combat and not allowed to ignore the safe zone wall. */
    public boolean isRestricted(Player player) {
        return isInCombat(player) && !player.hasPermission(Permissions.WARZONE_BYPASS);
    }

    public boolean isInCombat(Player player) {
        if (!resolve()) return false;
        try {
            return (boolean) isInCombat.invoke(manager, player);
        } catch (ReflectiveOperationException e) {
            fail(e);
            return false;
        }
    }

    /** Finds CyberCombat's manager again if CyberCombat was (re)loaded since last time. */
    private boolean resolve() {
        Plugin current = plugin.getServer().getPluginManager().getPlugin("CyberCombat");
        if (current == null || !current.isEnabled()) return false;
        if (current == combatPlugin && manager != null) return true;
        if (current == combatPlugin && failed) return false;

        combatPlugin = current;
        manager = null;
        failed = false;
        try {
            manager = current.getClass().getMethod("getCombatManager").invoke(current);
            if (manager == null) return false;
            isInCombat = manager.getClass().getMethod("isInCombat", Player.class);
            return true;
        } catch (ReflectiveOperationException e) {
            fail(e);
            return false;
        }
    }

    private void fail(Exception e) {
        if (!failed) {
            plugin.getLogger().log(Level.WARNING, "Couldn't read combat tags from CyberCombat", e);
        }
        failed = true;
        manager = null;
    }
}
