package me.sbpro.cybercombat.listeners;

import me.sbpro.cybercombat.manager.CombatManager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerKickEvent;
import org.bukkit.event.server.ServerCommandEvent;

import java.util.Locale;
import java.util.Set;

/**
 * Takes everyone out of combat when the server restarts or stops,
 * so the shutdown kick doesn't count as combat logging.
 * (Bukkit.restart(), used by /reboot, kicks everyone with RESTART_COMMAND before plugins are disabled.)
 */
public class CombatRestartListener implements Listener {

    private static final Set<String> SHUTDOWN_COMMANDS = Set.of(
            "stop", "restart", "minecraft:stop", "bukkit:restart", "spigot:restart"
    );

    private final CombatManager combatManager;

    public CombatRestartListener(CombatManager combatManager) {
        this.combatManager = combatManager;
    }

    /*
     * Runs before the quit event of the same kick, so the quit listener sees nobody in combat.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onKick(PlayerKickEvent event) {
        if (event.getCause() == PlayerKickEvent.Cause.RESTART_COMMAND) {
            combatManager.clearAll();
        }
    }

    // stop / restart from the console (e.g. a host's scheduled restart)
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onConsoleCommand(ServerCommandEvent event) {
        if (isShutdownCommand(event.getCommand())) {
            combatManager.clearAll();
        }
    }

    // /stop or /restart typed by a player
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerCommand(PlayerCommandPreprocessEvent event) {
        String command = event.getMessage().startsWith("/") ? event.getMessage().substring(1) : event.getMessage();
        if (isShutdownCommand(command) && event.getPlayer().hasPermission(permissionFor(command))) {
            combatManager.clearAll();
        }
    }

    private static String commandName(String command) {
        return command.trim().split(" ", 2)[0].toLowerCase(Locale.ROOT);
    }

    private static boolean isShutdownCommand(String command) {
        return SHUTDOWN_COMMANDS.contains(commandName(command));
    }

    private static String permissionFor(String command) {
        String name = commandName(command);
        return name.endsWith("stop") ? "minecraft.command.stop" : "bukkit.command.restart";
    }
}
