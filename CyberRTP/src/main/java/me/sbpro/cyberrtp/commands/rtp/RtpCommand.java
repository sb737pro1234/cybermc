package me.sbpro.cyberrtp.commands.rtp;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import me.sbpro.cyberrtp.CyberRTP;
import me.sbpro.cyberrtp.Messages;
import me.sbpro.cyberrtp.config.RtpDimension;

public class RtpCommand implements TabExecutor {

    private static final String ADMIN_PERMISSION = "cyber.rtp.admin";

    private final CyberRTP plugin;

    public RtpCommand(CyberRTP plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Messages.PLAYER_ONLY);
            return true;
        }

        // /rtp
        if (args.length == 0) {
            plugin.tracker().recordOrigin(player);
            player.openInventory(new RtpMenuHolder(plugin.configManager()).getInventory());
            return true;
        }

        if (args.length == 1) {
            // /rtp admin
            if (args[0].equalsIgnoreCase("admin")) {
                if (!player.hasPermission(ADMIN_PERMISSION)) {
                    player.sendMessage(Messages.NO_PERMISSION);
                    return true;
                }
                plugin.openAdmin(player);
                return true;
            }

            // /rtp <overworld|nether|end>
            RtpDimension dimension = RtpDimension.fromKey(args[0]);
            if (dimension != null) {
                plugin.tracker().recordOrigin(player);
                plugin.tracker().start(player, dimension);
                return true;
            }
        }

        player.sendMessage(Messages.usage(player.hasPermission(ADMIN_PERMISSION)));
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (args.length != 1) {
            return List.of();
        }

        List<String> options = new ArrayList<>();
        for (RtpDimension dimension : RtpDimension.values()) {
            options.add(dimension.key());
        }
        if (sender.hasPermission(ADMIN_PERMISSION)) {
            options.add("admin");
        }

        String typed = args[0].toLowerCase();
        options.removeIf(option -> !option.startsWith(typed));
        return options;
    }
}
