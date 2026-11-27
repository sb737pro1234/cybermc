package me.sbpro.cyberstaff.sus;

import me.sbpro.cyberstaff.Messages;
import org.bukkit.Bukkit;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.TooltipDisplay;

import me.sbpro.cyberstaff.CyberStaff;
import me.sbpro.cyberstaff.report.ReportManager;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class SusMenu {

    /** Bottom row: 45 previous, 49 page, 51 add note, 53 next. */
    public static final int SLOT_ADD = 51;

    private SusMenu() {
    }

    public static void open(
            Player player,
            SusManager manager,
            int requestedPage
    ) {

        ReportManager reports =
                JavaPlugin.getPlugin(CyberStaff.class).getReportManager();

        /*
         * Players with staff SUS notes, plus anyone players have
         * reported (even with no staff notes yet), sorted by name.
         */
        List<SusPlayer> players =
                new ArrayList<>(manager.getPlayers());

        Set<UUID> listed = new HashSet<>();
        players.forEach(susPlayer -> listed.add(susPlayer.uuid()));

        reports.reportedPlayers().forEach((uuid, name) -> {
            if (listed.add(uuid)) {
                players.add(new SusPlayer(uuid, name, List.of()));
            }
        });

        players.sort(Comparator.comparing(SusPlayer::name, String.CASE_INSENSITIVE_ORDER));

        int totalPages =
                Math.max(
                        1,
                        (int) Math.ceil(
                                players.size() / 45.0
                        )
                );

        int page =
                Math.max(
                        0,
                        Math.min(
                                requestedPage,
                                totalPages - 1
                        )
                );

        SusMenuHolder holder =
                new SusMenuHolder(
                        page,
                        players
                );

        Inventory inventory =
                Bukkit.createInventory(
                        holder,
                        54,
                        Messages.susPlayersTitle((page + 1))
                );

        int start =
                page * 45;

        int end =
                Math.min(
                        start + 45,
                        players.size()
                );

        for (int index = start; index < end; index++) {

            SusPlayer susPlayer =
                    players.get(index);

            int slot =
                    index - start;

            ItemStack skull =
                    new ItemStack(Material.PLAYER_HEAD);

            SkullMeta meta =
                    (SkullMeta) skull.getItemMeta();

            if (meta == null) {
                continue;
            }

            meta.setOwningPlayer(
                    Bukkit.getOfflinePlayer(
                            susPlayer.uuid()
                    )
            );

            skull.setData(
                    DataComponentTypes.TOOLTIP_DISPLAY,
                    TooltipDisplay.tooltipDisplay()
                            .addHiddenComponents(
                                    DataComponentTypes.PROFILE
                            )
                            .build()
            );

            meta.displayName(
                    Messages.susPlayerName(susPlayer.name())
            );

            List<Component> lore =
                    new ArrayList<>();

            /*
             * SUS reasons: "Hacking 4/5 - SBPro", then the average.
             */
            if (!susPlayer.notes().isEmpty()) {

                for (SusNote note :
                        susPlayer.notes()) {

                    lore.add(
                            Messages.susHeadNote(note)
                    );
                }

                lore.add(Component.empty());

                lore.add(
                        Messages.susAverageConfidence(
                                susPlayer.notes()
                                        .stream()
                                        .mapToInt(SusNote::confidence)
                                        .average()
                                        .orElse(0)
                        )
                );

                lore.add(Component.empty());
            }

            /*
             * Player reports: "Reports:" then "Hacking: 3".
             */
            Map<String, Integer> reportCounts =
                    reports.countsFor(susPlayer.uuid());

            if (!reportCounts.isEmpty()) {

                lore.add(Messages.SUS_REPORTS_HEADER);

                reportCounts.forEach((reason, count) ->
                        lore.add(Messages.susReportCount(reason, count)));

                lore.add(Component.empty());
            }

            /*
             * Any click opens the player's SUS dialog.
             */
            lore.add(
                    Messages.SUS_LORE_MANAGE
            );

            meta.lore(lore);

            skull.setItemMeta(meta);

            inventory.setItem(
                    slot,
                    skull
            );
        }

        /*
         * Previous page.
         */
        if (page > 0) {

            inventory.setItem(
                    45,
                    item(
                            Material.ARROW,
                            Messages.SUS_PREVIOUS_PAGE
                    )
            );
        }

        /*
         * Page indicator.
         */
        inventory.setItem(
                49,
                item(
                        Material.BOOK,
                        Messages.susPage((page + 1), totalPages)
                )
        );

        /*
         * Add SUS note: pick a player -> reason -> confidence.
         */
        if (player.hasPermission("cyber.staff.sus.add")) {

            ItemStack add =
                    item(
                            Material.LIME_DYE,
                            Messages.SUS_ADD_NOTE_ITEM
                    );

            ItemMeta addMeta = add.getItemMeta();
            addMeta.lore(List.of(Messages.SUS_ADD_NOTE_LORE));
            add.setItemMeta(addMeta);

            inventory.setItem(
                    SLOT_ADD,
                    add
            );
        }

        /*
         * Next page.
         */
        if (page < totalPages - 1) {

            inventory.setItem(
                    53,
                    item(
                            Material.ARROW,
                            Messages.SUS_NEXT_PAGE
                    )
            );
        }

        player.openInventory(inventory);
    }

    private static ItemStack item(
            Material material,
            Component name
    ) {

        ItemStack item =
                new ItemStack(material);

        ItemMeta meta =
                item.getItemMeta();

        if (meta != null) {
            meta.displayName(name);
            item.setItemMeta(meta);
        }

        return item;
    }
}