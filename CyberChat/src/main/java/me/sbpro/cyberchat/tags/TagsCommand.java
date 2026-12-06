package me.sbpro.cyberchat.tags;

import me.sbpro.cyberchat.CyberChat;
import me.sbpro.cyberchat.Messages;
import me.sbpro.cyberchat.tags.note.TagNoteManager;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

/**
 * /tags opens the menu. Admin: create, edit, remove, list, reload (cyber.tags.admin) and give (cyber.tags.give).
 */
public class TagsCommand implements TabExecutor {

    public static final String COMMAND_PERMISSION = "cyber.tags.command";
    public static final String ADMIN_PERMISSION = "cyber.tags.admin";
    public static final String GIVE_PERMISSION = "cyber.tags.give";

    private final CyberChat plugin;
    private final TagManager manager;
    private final TagNoteManager notes;

    public TagsCommand(CyberChat plugin, TagManager manager, TagNoteManager notes) {
        this.plugin = plugin;
        this.manager = manager;
        this.notes = notes;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(COMMAND_PERMISSION)) {
            sender.sendMessage(Messages.NO_PERMISSION);
            return true;
        }

        // /tags
        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                if (isAdmin(sender)) sender.sendMessage(Messages.TAGS_USAGE);
                else sender.sendMessage(Messages.PLAYER_ONLY);
                return true;
            }
            TagMenu.open(player, manager, 0);
            return true;
        }

        String sub = args[0].toLowerCase();

        // /tags give <player> <name>
        if (sub.equals("give")) {
            if (!sender.hasPermission(GIVE_PERMISSION)) {
                sender.sendMessage(Messages.NO_PERMISSION);
                return true;
            }
            give(sender, args);
            return true;
        }

        if (!isAdmin(sender)) {
            if (sender instanceof Player player) TagMenu.open(player, manager, 0);
            else sender.sendMessage(Messages.NO_PERMISSION);
            return true;
        }

        switch (sub) {
            case "create" -> create(sender, args);
            case "edit" -> edit(sender, args);
            case "remove", "delete" -> remove(sender, args);
            case "list" -> list(sender);
            case "reload" -> {
                plugin.reloadConfig();
                manager.reload();
                sender.sendMessage(Messages.TAGS_RELOADED);
            }
            default -> sender.sendMessage(Messages.TAGS_USAGE);
        }
        return true;
    }

    // /tags create <name> <tag...>
    private void create(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(Messages.TAGS_CREATE_USAGE);
            return;
        }
        String name = args[1];
        if (!TagManager.VALID_NAME.matcher(name).matches()) {
            sender.sendMessage(Messages.TAG_INVALID_NAME);
            return;
        }
        if (manager.getTag(name) != null) {
            sender.sendMessage(Messages.tagExists(name));
            return;
        }
        String display = displayFrom(sender, args);
        if (display == null) return;

        if (!manager.create(name, display)) {
            sender.sendMessage(Messages.TAG_SAVE_FAILED);
            return;
        }
        sender.sendMessage(Messages.tagCreated(manager.getTag(name)));
    }

    // /tags edit <name> <tag...>
    private void edit(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(Messages.TAGS_EDIT_USAGE);
            return;
        }
        if (manager.getTag(args[1]) == null) {
            sender.sendMessage(Messages.unknownTag(args[1]));
            return;
        }
        String display = displayFrom(sender, args);
        if (display == null) return;

        if (!manager.edit(args[1], display)) {
            sender.sendMessage(Messages.TAG_SAVE_FAILED);
            return;
        }
        sender.sendMessage(Messages.tagEdited(manager.getTag(args[1])));
    }

    // /tags remove <name>
    private void remove(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(Messages.TAGS_REMOVE_USAGE);
            return;
        }
        Tag tag = manager.getTag(args[1]);
        if (tag == null) {
            sender.sendMessage(Messages.unknownTag(args[1]));
            return;
        }
        manager.remove(tag.id());
        sender.sendMessage(Messages.tagRemoved(tag));
    }

    // /tags list
    private void list(CommandSender sender) {
        List<Tag> tags = manager.getTags();
        if (tags.isEmpty()) {
            sender.sendMessage(Messages.TAG_LIST_EMPTY);
            return;
        }
        sender.sendMessage(Messages.tagListHeader(tags.size()));
        tags.forEach(tag -> sender.sendMessage(Messages.tagListEntry(tag)));
    }

    // /tags give <player> <name>
    private void give(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(Messages.TAGS_GIVE_USAGE);
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage(Messages.playerNotFound(args[1]));
            return;
        }
        Tag tag = manager.getTag(args[2]);
        if (tag == null) {
            sender.sendMessage(Messages.unknownTag(args[2]));
            return;
        }
        if (target.getInventory().firstEmpty() == -1) {
            sender.sendMessage(Messages.inventoryFull(target.getName()));
            return;
        }

        ItemStack note = notes.create(tag);
        target.getInventory().addItem(note);
        target.sendMessage(Messages.tagNoteReceived(tag));
        if (sender != target) sender.sendMessage(Messages.tagNoteGiven(target.getName(), tag));
        plugin.getLogger().info(sender.getName() + " gave " + target.getName() + " a " + tag.id() + " tag note.");
    }

    /** Joins everything after the name into the tag text and checks it; null (with a message sent) if invalid. */
    private static String displayFrom(CommandSender sender, String[] args) {
        String display = String.join(" ", Arrays.copyOfRange(args, 2, args.length));
        String plain = Messages.plainTagText(display);
        if (plain.isBlank()) {
            sender.sendMessage(Messages.TAG_EMPTY);
            return null;
        }
        if (plain.length() > TagManager.MAX_DISPLAY_LENGTH) {
            sender.sendMessage(Messages.tagTooLong(TagManager.MAX_DISPLAY_LENGTH));
            return null;
        }
        return display;
    }

    private static boolean isAdmin(CommandSender sender) {
        return sender.hasPermission(ADMIN_PERMISSION);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        boolean admin = isAdmin(sender);
        boolean canGive = sender.hasPermission(GIVE_PERMISSION);

        if (args.length == 1) {
            Stream<String> subs = Stream.concat(
                    admin ? Stream.of("create", "edit", "remove", "list", "reload") : Stream.empty(),
                    canGive ? Stream.of("give") : Stream.empty());
            return filter(subs, args[0]);
        }

        String sub = args[0].toLowerCase();
        if (args.length == 2 && admin && (sub.equals("edit") || sub.equals("remove") || sub.equals("delete"))) {
            return filter(tagNames(), args[1]);
        }
        if (args.length == 3 && admin && sub.equals("edit")) {
            Tag tag = manager.getTag(args[1]);
            return tag == null ? List.of() : List.of(tag.display());
        }
        if (sub.equals("give") && canGive) {
            if (args.length == 2) return filter(Bukkit.getOnlinePlayers().stream().map(Player::getName), args[1]);
            if (args.length == 3) return filter(tagNames(), args[2]);
        }
        return List.of();
    }

    private Stream<String> tagNames() {
        return manager.getTags().stream().map(Tag::name);
    }

    private static List<String> filter(Stream<String> options, String typed) {
        String lower = typed.toLowerCase();
        return options.filter(option -> option.toLowerCase().startsWith(lower)).toList();
    }
}
