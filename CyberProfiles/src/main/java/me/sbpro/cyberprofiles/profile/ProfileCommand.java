package me.sbpro.cyberprofiles.profile;

import me.sbpro.cyberprofiles.Messages;
import me.sbpro.cyberprofiles.friends.FriendActions;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class ProfileCommand implements TabExecutor {

    private final ProfileMenu menu;

    public ProfileCommand(ProfileMenu menu) {
        this.menu = menu;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, String[] args) {

        if (!(sender instanceof Player player)) {
            sender.sendMessage(Messages.PLAYER_ONLY);
            return true;
        }

        if (!player.hasPermission("cyber.profile")) {
            player.sendMessage(Messages.NO_PERMISSION);
            return true;
        }

        // /profile
        if (args.length == 0) {
            menu.open(player, player);
            return true;
        }

        // /profile <PLAYER>
        OfflinePlayer target = FriendActions.findPlayer(args[0]);

        if (target == null) {
            player.sendMessage(Messages.PROFILE_PLAYER_NEVER_JOINED);
            return true;
        }

        menu.open(player, target);
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, String[] args) {

        List<String> options = new ArrayList<>();

        if (args.length == 1) {
            String typed = args[0].toLowerCase();
            for (Player online : Bukkit.getOnlinePlayers()) {
                if (online.getName().toLowerCase().startsWith(typed)) {
                    options.add(online.getName());
                }
            }
        }

        return options;
    }
}
