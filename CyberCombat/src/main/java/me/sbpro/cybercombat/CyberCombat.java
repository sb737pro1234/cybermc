package me.sbpro.cybercombat;

import me.sbpro.cybercombat.listeners.CombatCommandListener;
import me.sbpro.cybercombat.listeners.CombatDeathListener;
import me.sbpro.cybercombat.listeners.CombatJoinListener;
import me.sbpro.cybercombat.listeners.CombatListener;
import me.sbpro.cybercombat.listeners.CombatQuitListener;
import me.sbpro.cybercombat.listeners.CombatRestartListener;
import me.sbpro.cybercombat.manager.CombatManager;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

public final class CyberCombat extends JavaPlugin {

    private CombatManager combatManager;

    @Override
    public void onEnable() {
        combatManager = new CombatManager(this);

        List<Listener> listeners = List.of(
                new CombatListener(combatManager),        // tagging on PvP damage
                new CombatCommandListener(combatManager), // command block while tagged
                new CombatQuitListener(combatManager),    // combat-log punishment
                new CombatJoinListener(combatManager),    // "you died" title after a combat log
                new CombatDeathListener(combatManager),   // untag victim + killer
                new CombatRestartListener(combatManager)  // untag everyone on stop/restart
        );
        listeners.forEach(listener -> getServer().getPluginManager().registerEvents(listener, this));

        combatManager.startTimer();

        getLogger().info("CyberCombat has been enabled!");
    }

    @Override
    public void onDisable() {
        if (combatManager != null) {
            combatManager.stopTimer();
            // Server stopping/restarting: nobody should be killed for combat logging
            combatManager.clearAll();
        }

        getLogger().info("CyberCombat has been disabled!");
    }

    public CombatManager getCombatManager() {
        return combatManager;
    }
}
