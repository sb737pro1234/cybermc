package me.sbpro.cyberserverutils.commands.reboot;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import me.sbpro.cyberserverutils.CyberServerUtils;
import me.sbpro.cyberserverutils.Messages;

/**
 * /reboot: 60 second countdown, then Bukkit.restart(). The action bar counts down every second;
 * chat + bell only at the steps below. Moved from CyberSurvival.
 */
public final class RebootCommand implements CommandExecutor, TabCompleter {

    private static final String PERMISSION = "cyber.restart";

    private static final int COUNTDOWN_SECONDS = 60;
    private static final List<Integer> ANNOUNCE_AT = List.of(60, 30, 15, 10, 5, 3, 2, 1);
    // Last seconds where players are frozen, like before an entity clear
    private static final int FREEZE_SECONDS = 5;
    public static final String BYPASS_PERMISSION = "cyber.reboot.bypass";

    private final CyberServerUtils plugin;
    // Present on the player = reboot chat messages (and bell) off. CyberSurvival's /settings uses the same key;
    // the action bar countdown always shows.
    private final NamespacedKey chatOffKey;
    private BukkitTask task;
    private int remaining;
    // Stays true from the freeze until the server is gone (or /reboot cancel)
    private boolean frozen;

    public RebootCommand(CyberServerUtils plugin) {
        this.plugin = plugin;
        this.chatOffKey = new NamespacedKey(plugin, "reboot_chat_off");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        if (!sender.hasPermission(PERMISSION)) {
            sender.sendMessage(Messages.NO_PERMISSION);
            return true;
        }

        // /reboot cancel
        if (args.length == 1 && args[0].equalsIgnoreCase("cancel")) {
            if (task == null) {
                sender.sendMessage(Messages.REBOOT_NOT_RUNNING);
                return true;
            }
            cancel();
            Bukkit.broadcast(Messages.REBOOT_CANCELLED);
            return true;
        }

        if (args.length > 0) {
            sender.sendMessage(Messages.usageReboot(label));
            return true;
        }

        // /reboot
        if (task != null) {
            sender.sendMessage(Messages.REBOOT_ALREADY_RUNNING);
            return true;
        }
        remaining = COUNTDOWN_SECONDS;
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 0L, 20L);
        return true;
    }

    private void tick() {
        if (remaining <= 0) {
            // Stop the countdown but stay frozen until everyone is kicked
            task.cancel();
            task = null;
            // Needs restart-script in spigot.yml, otherwise this is a normal shutdown
            Bukkit.restart();
            return;
        }

        if (remaining <= FREEZE_SECONDS) {
            frozen = true;
        }

        boolean announce = ANNOUNCE_AT.contains(remaining);
        if (announce) {
            Bukkit.getConsoleSender().sendMessage(Messages.rebootWarning(remaining));
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.sendActionBar(Messages.rebootWarning(remaining));
            if (frozen && !player.hasPermission(BYPASS_PERMISSION)) {
                player.showTitle(Messages.rebootFreezeTitle(remaining));
            }
            if (announce && chatEnabled(player)) {
                player.sendMessage(Messages.rebootWarning(remaining));
                player.playSound(Messages.SOUND_REBOOT_WARNING);
            }
        }
        remaining--;
    }

    private boolean chatEnabled(Player player) {
        return !player.getPersistentDataContainer().has(chatOffKey);
    }

    public void cancel() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        if (frozen) {
            frozen = false;
            for (Player player : Bukkit.getOnlinePlayers()) {
                player.clearTitle();
            }
        }
    }

    /** True for players without the bypass in the last seconds before the reboot. */
    public boolean frozen(Player player) {
        return frozen && !player.hasPermission(BYPASS_PERMISSION);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        List<String> options = new ArrayList<>();
        if (args.length == 1 && sender.hasPermission(PERMISSION) && "cancel".startsWith(args[0].toLowerCase())) {
            options.add("cancel");
        }
        return options;
    }
}
