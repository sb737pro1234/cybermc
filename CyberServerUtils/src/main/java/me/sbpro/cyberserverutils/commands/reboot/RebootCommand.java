package me.sbpro.cyberserverutils.commands.reboot;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.Bukkit;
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

    private final CyberServerUtils plugin;
    private BukkitTask task;
    private int remaining;

    public RebootCommand(CyberServerUtils plugin) {
        this.plugin = plugin;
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
            cancel();
            // Needs restart-script in spigot.yml, otherwise this is a normal shutdown
            Bukkit.restart();
            return;
        }

        boolean announce = ANNOUNCE_AT.contains(remaining);
        if (announce) {
            Bukkit.broadcast(Messages.rebootWarning(remaining));
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.sendActionBar(Messages.rebootWarning(remaining));
            if (announce) {
                player.playSound(Messages.SOUND_REBOOT_WARNING);
            }
        }
        remaining--;
    }

    public void cancel() {
        if (task != null) {
            task.cancel();
            task = null;
        }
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
