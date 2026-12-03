package me.sbpro.cyberhomes.menu;

import me.sbpro.cyberhomes.Messages;
import me.sbpro.cyberhomes.CyberHomes;
import me.sbpro.cyberhomes.model.Home;
import me.sbpro.cyberhomes.util.TextInput;
import org.bukkit.entity.Player;

public class RenameHomeMenu {

    private static final int MAX_NAME_LENGTH = 24;

    private final CyberHomes plugin;

    private final Player viewer;

    private final Player target;

    private final int homeNumber;

    public RenameHomeMenu(
            CyberHomes plugin,
            Player viewer,
            Player target,
            int homeNumber
    ) {

        this.plugin = plugin;
        this.viewer = viewer;
        this.target = target;
        this.homeNumber = homeNumber;
    }

    /** Text input dialog with the current name. Confirm renames, Cancel goes back to the homes menu. */
    public void open() {

        Home home =
                plugin.getHomesManager().getHome(
                        target.getUniqueId(),
                        homeNumber
                );

        if (home == null) {

            viewer.sendMessage(Messages.HOME_NOT_EXIST);

            return;
        }

        String currentName =
                home.getName() == null || home.getName().isBlank()
                        ? "Home " + homeNumber
                        : home.getName();

        TextInput.open(
                plugin,
                viewer,
                Messages.RENAME_TITLE,
                Messages.RENAME_LABEL,
                currentName,
                MAX_NAME_LENGTH,
                newName -> {

                    plugin.getHomesManager().renameHome(
                            target.getUniqueId(),
                            homeNumber,
                            newName
                    );

                    viewer.sendMessage(Messages.homeRenamed(newName));

                    new HomesMenu(
                            plugin,
                            viewer,
                            target
                    ).open();
                },
                () -> new HomesMenu(
                        plugin,
                        viewer,
                        target
                ).open()
        );
    }

}
