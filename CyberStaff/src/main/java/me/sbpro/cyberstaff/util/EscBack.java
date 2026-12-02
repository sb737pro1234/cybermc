package me.sbpro.cyberstaff.util;

import org.bukkit.entity.Player;

/**
 * An inventory menu that goes somewhere when the player presses Esc (normally the same place
 * as its Back button) instead of just closing. Handled by {@link MenuReturn}.
 */
public interface EscBack {

    /** Opens the previous menu. Runs one tick after the player closed this one. */
    void onEsc(Player player);
}
