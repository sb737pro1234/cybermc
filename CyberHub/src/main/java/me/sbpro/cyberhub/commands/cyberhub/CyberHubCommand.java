package me.sbpro.cyberhub.commands.cyberhub;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;
import org.bukkit.util.Vector;

import me.sbpro.cyberhub.CyberHub;
import me.sbpro.cyberhub.Messages;
import me.sbpro.cyberhub.launchpad.Launchpad;
import me.sbpro.cyberhub.launchpad.LaunchpadManager;
import me.sbpro.cyberhub.launchpad.LaunchpadWand;

/**
 * /cyberhub launchpad wand <pad>     — get the wand for a pad (creates the pad if new)
 * /cyberhub launchpad peak <pad>     — set the peak to where you're standing
 * /cyberhub launchpad landing <pad>  — set the landing to where you're standing
 * /cyberhub launchpad delete <pad>
 * /cyberhub launchpad list
 */
public final class CyberHubCommand implements TabExecutor {

    private static final List<String> ROOT = List.of("launchpad");
    private static final List<String> LAUNCHPAD = List.of("wand", "peak", "landing", "delete", "list");

    private final CyberHub plugin;
    private final LaunchpadManager launchpads;

    public CyberHubCommand(CyberHub plugin, LaunchpadManager launchpads) {
        this.plugin = plugin;
        this.launchpads = launchpads;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0 || !args[0].equalsIgnoreCase("launchpad")) {
            sender.sendMessage(usage("/" + label + " launchpad <wand|peak|landing|delete|list> [pad]"));
            return true;
        }

        if (args.length < 2) {
            sender.sendMessage(usage("/" + label + " launchpad <wand|peak|landing|delete|list> [pad]"));
            return true;
        }

        String sub = args[1].toLowerCase(Locale.ROOT);
        if (sub.equals("list")) {
            list(sender);
            return true;
        }

        if (!LAUNCHPAD.contains(sub)) {
            sender.sendMessage(usage("/" + label + " launchpad <wand|peak|landing|delete|list> [pad]"));
            return true;
        }

        if (args.length < 3) {
            sender.sendMessage(usage("/" + label + " launchpad " + sub + " <pad>"));
            return true;
        }

        String name = LaunchpadManager.normaliseName(args[2]);
        if (name == null) {
            sender.sendMessage(error("Pad names can only use letters, numbers, - and _ (max 32)."));
            return true;
        }

        if (sub.equals("delete")) {
            Launchpad pad = launchpads.get(name);
            if (pad == null) {
                sender.sendMessage(error("No launchpad called '" + name + "'."));
                return true;
            }
            launchpads.delete(pad);
            sender.sendMessage(info("Deleted launchpad ", name, "."));
            return true;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage(Messages.PLAYER_ONLY);
            return true;
        }

        switch (sub) {
            case "wand" -> {
                Launchpad pad = launchpads.get(name);
                if (pad == null) {
                    pad = launchpads.create(name, player.getWorld().getName());
                    player.sendMessage(info("Created launchpad ", name, ". Set its peak and landing next."));
                }
                player.getInventory().addItem(LaunchpadWand.create(plugin, pad))
                        .values().forEach(left -> player.getWorld().dropItem(player.getLocation(), left));
                player.sendMessage(info("Gave you the wand for ", name,
                        ". Left-click blocks to add, right-click to remove."));
            }
            case "peak", "landing" -> {
                Launchpad pad = launchpads.get(name);
                if (pad == null) {
                    player.sendMessage(error("No launchpad called '" + name + "'. Use /" + label
                            + " launchpad wand " + name + " to create it."));
                    return true;
                }
                if (!player.getWorld().getName().equals(pad.world())) {
                    player.sendMessage(error("Launchpad '" + name + "' is in world " + pad.world() + "."));
                    return true;
                }

                Vector here = player.getLocation().toVector();
                if (sub.equals("peak")) pad.peak(here);
                else pad.landing(here);
                launchpads.save();

                player.sendMessage(info("Set the " + sub + " of ", name, " to " + format(here) + "."));
                if (pad.isReady() && pad.blocks().isEmpty()) {
                    player.sendMessage(info("", name, " has no blocks yet — use the wand to add some."));
                }
            }
            default -> sender.sendMessage(usage("/" + label + " launchpad <wand|peak|landing|delete|list> [pad]"));
        }
        return true;
    }

    private void list(CommandSender sender) {
        if (launchpads.all().isEmpty()) {
            sender.sendMessage(info("No launchpads yet. Use ", "/cyberhub launchpad wand <pad>", " to make one."));
            return;
        }

        sender.sendMessage(Messages.PREFIX.append(Component.text("Launchpads:", NamedTextColor.WHITE)));
        for (Launchpad pad : launchpads.all()) {
            Component status = pad.isReady()
                    ? Component.text("ready", NamedTextColor.GREEN)
                    : Component.text("needs " + (pad.peak() == null ? (pad.landing() == null ? "peak + landing" : "peak") : "landing"),
                            NamedTextColor.RED);

            sender.sendMessage(Component.text(" • ", NamedTextColor.DARK_GRAY)
                    .append(Component.text(pad.name(), Messages.CYBER_BLUE))
                    .append(Component.text(" (" + pad.world() + ", " + pad.blocks().size() + " blocks) ", NamedTextColor.GRAY))
                    .append(status));
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> options = switch (args.length) {
            case 1 -> ROOT;
            case 2 -> args[0].equalsIgnoreCase("launchpad") ? LAUNCHPAD : List.of();
            case 3 -> {
                if (!args[0].equalsIgnoreCase("launchpad") || args[1].equalsIgnoreCase("list")) yield List.of();
                List<String> names = new ArrayList<>();
                for (Launchpad pad : launchpads.all()) names.add(pad.name());
                yield names;
            }
            default -> List.of();
        };
        return StringUtil.copyPartialMatches(args[args.length - 1], options, new ArrayList<>());
    }

    private static String format(Vector v) {
        return String.format(Locale.ROOT, "%.1f, %.1f, %.1f", v.getX(), v.getY(), v.getZ());
    }

    private static Component usage(String text) {
        return Messages.PREFIX.append(Component.text("Usage: " + text, NamedTextColor.RED));
    }

    private static Component error(String text) {
        return Messages.PREFIX.append(Component.text(text, NamedTextColor.RED));
    }

    private static Component info(String before, String highlight, String after) {
        return Messages.PREFIX
                .append(Component.text(before, NamedTextColor.WHITE))
                .append(Component.text(highlight, Messages.CYBER_BLUE))
                .append(Component.text(after, NamedTextColor.WHITE));
    }
}
