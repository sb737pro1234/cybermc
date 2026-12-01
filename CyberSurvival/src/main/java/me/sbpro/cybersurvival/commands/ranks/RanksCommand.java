package me.sbpro.cybersurvival.commands.ranks;

import me.sbpro.cybersurvival.CyberSurvival;
import me.sbpro.cybersurvival.Messages;
import me.sbpro.cybersurvival.commands.ranks.note.RankNoteManager;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

public class RanksCommand implements CommandExecutor, TabCompleter {

    private static final TextColor PLAYER_COLOR = NamedTextColor.WHITE;
    private static final TextColor JESTER_COLOR = TextColor.color(0x6EE7B7);
    private static final TextColor SQUIRE_COLOR = TextColor.color(0x60A5FA);
    private static final TextColor BISHOP_COLOR = TextColor.color(0xA78BFA);
    private static final TextColor KNIGHT_COLOR = TextColor.color(0xF472B6);
    private static final TextColor LORD_COLOR = TextColor.color(0xFB923C);
    private static final TextColor KING_COLOR = TextColor.color(0xFDE047);
    private static final TextColor CYBER_COLOR = TextColor.color(0x008BD1);

    private static final String GIVE_PERMISSION = "cyber.ranks.give";

    private final CyberSurvival plugin;
    private final RankNoteManager notes;

    public RanksCommand(CyberSurvival plugin, RankNoteManager notes) {
        this.plugin = plugin;
        this.notes = notes;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        // /ranks give <player> <rank>
        if (args.length > 0 && args[0].equalsIgnoreCase("give")) {
            give(sender, args);
            return true;
        }

        // /ranks
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Messages.PLAYER_ONLY);
            return true;
        }

        RanksMenuHolder holder = new RanksMenuHolder();
        Inventory ranks = Bukkit.createInventory(holder, 45, Messages.RANKS_TITLE);
        holder.setInventory(ranks);

        ranks.setItem(10, rank(PLAYER_COLOR, "Player",
                "Can access to 2 homes.",
                "Can select a cosmetic tag.",
                "Can rename items in an anvil using color codes.",
                "Can change nickname.",
                "Can list up to 9 items on the auction house."));
        ranks.setItem(12, rank(JESTER_COLOR, "Jester",
                "Can use chat colors.",
                "Can clear own inventory.",
                "Can use the /craft command."));
        ranks.setItem(14, rank(SQUIRE_COLOR, "Squire",
                "Can hideplayers from view.",
                "Can use the /nightvision command.",
                "Can use the /smithingtable command.",
                "Can use the /stonecutter command.",
                "Can use the /cartographytable command.",
                "Can use the /loom command.",
                "Can use the /rename command.",
                "Can use the /anvil command."));
        ranks.setItem(16, rank(BISHOP_COLOR, "Bishop",
                "Can set up to 3 homes.",
                "Can use fastplace with a range of 16 blocks."));
        ranks.setItem(28, rank(KNIGHT_COLOR, "Knight",
                "Join and leave messages visible by all players.",
                "Can set up to 4 homes.",
                "Can use fastplace with a range of 32 blocks.",
                "Can list up to 18 items on the auction house."));
        ranks.setItem(30, rank(LORD_COLOR, "Lord",
                "Can set up to 5 homes.",
                "Can use up to 4 enderchest rows.",
                "Can use fastplace with a range of 64 blocks.",
                "Can list up to 27 items on the auction house."));
        ranks.setItem(32, rank(KING_COLOR, "King",
                "Can set up to 6 homes.",
                "Can use up to 5 enderchest rows.",
                "Can use fastplace with a range of 128 blocks.",
                "Can list up to 36 items on the auction house."));
        ranks.setItem(34, rank(CYBER_COLOR, "Cyber",
                "Can use custom chat colors.",
                "Can set up to 7 homes.",
                "Can use up to 6 enderchest rows.",
                "Can list up to 45 items on the auction house."));

        player.openInventory(ranks);
        return true;
    }

    private void give(CommandSender sender, String[] args) {
        if (!sender.hasPermission(GIVE_PERMISSION)) {
            sender.sendMessage(Messages.NO_PERMISSION);
            return;
        }
        if (args.length != 3) {
            sender.sendMessage(Messages.USAGE_RANKS_GIVE);
            return;
        }

        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage(Messages.PLAYER_NOT_FOUND);
            return;
        }

        Rank rank = Ranks.byId(args[2]);
        if (rank == null) {
            sender.sendMessage(Messages.UNKNOWN_RANK);
            return;
        }

        // Checked here too, so a note that can't be redeemed is never given out
        if (!RankGroups.isAvailable()) {
            sender.sendMessage(Messages.LUCKPERMS_UNAVAILABLE);
            return;
        }
        if (!RankGroups.groupExists(rank)) {
            sender.sendMessage(Messages.rankGroupMissing(rank.group()));
            return;
        }

        if (target.getInventory().firstEmpty() == -1) {
            sender.sendMessage(Messages.rankGiveInventoryFull(target.getName()));
            return;
        }

        target.getInventory().addItem(notes.create(rank));
        plugin.getLogger().info(sender.getName() + " gave " + target.getName() + " a " + rank.id() + " rank note.");

        sender.sendMessage(Messages.rankNoteGiven(target.getName(), rank));
        target.sendMessage(Messages.rankNoteReceived(rank));
        target.playSound(Messages.SOUND_RANK_REDEEMED);
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (!sender.hasPermission(GIVE_PERMISSION)) return List.of();

        if (args.length == 1) return partial(args[0], Stream.of("give"));
        if (!args[0].equalsIgnoreCase("give")) return List.of();
        if (args.length == 2) return partial(args[1], Bukkit.getOnlinePlayers().stream().map(Player::getName));
        if (args.length == 3) return partial(args[2], Ranks.RANKS.stream().map(Rank::id));
        return List.of();
    }

    private static List<String> partial(String input, Stream<String> options) {
        String lower = input.toLowerCase(Locale.ROOT);
        return options.filter(option -> option.toLowerCase(Locale.ROOT).startsWith(lower)).toList();
    }

    private ItemStack rank(TextColor color, String name, String... perks) {
        ItemStack item = new ItemStack(Material.BOOK);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Messages.rankName(color, name));
        meta.lore(Messages.rankPerks(color, perks));
        item.setItemMeta(meta);
        return item;
    }
}
