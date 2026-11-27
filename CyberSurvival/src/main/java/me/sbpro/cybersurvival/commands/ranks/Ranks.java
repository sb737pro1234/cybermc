package me.sbpro.cybersurvival.commands.ranks;

import java.util.List;
import java.util.Locale;

/**
 * Ranks that can be given with /ranks give, lowest to highest (the order matters: a note can't be used by a player
 * who already has that rank or a higher one). The second value is the LuckPerms group name (lower case).
 */
public final class Ranks {

    private Ranks() {}

    public static final List<Rank> RANKS = List.of(
            new Rank("jester", "rank-2", "&#6EE7B7&lJ&#5CDEB4&le&#4AD4B0&ls&#38CBAD&lt&#26C1A9&le&#14B8A6&lr"),
            new Rank("squire", "rank-3", "&#60A5FA&lS&#5498F7&lq&#488BF4&lu&#3D7DF1&li&#3170EE&lr&#2563EB&le"),
            new Rank("bishop", "rank-4", "&#A78BFA&lB&#9E7BF7&li&#966BF5&ls&#8D5AF2&lh&#854AF0&lo&#7C3AED&lp"),
            new Rank("knight", "rank-5", "&#F472B6&lK&#EF63A9&ln&#EA549D&li&#E54590&lg&#E03684&lh&#DB2777&lt"),
            new Rank("lord", "rank-6", "&#FB923C&lL&#F57F2C&lo&#F06B1C&lr&#EA580C&ld"),
            new Rank("king", "rank-7", "&#FDE047&lK&#FACA33&li&#F8B41F&ln&#F59E0B&lg"),
            new Rank("cyber", "rank-8", "&#008BD1&lC&#0080C0&ly&#0075AF&lb&#00699D&le&#005E8C&lr")
    );

    /** Rank by id (case-insensitive), or null. */
    public static Rank byId(String id) {
        if (id == null) return null;
        String lower = id.toLowerCase(Locale.ROOT);
        for (Rank rank : RANKS) {
            if (rank.id().equals(lower)) return rank;
        }
        return null;
    }

    /** The rank and every rank above it. */
    public static List<Rank> atLeast(Rank rank) {
        return RANKS.subList(RANKS.indexOf(rank), RANKS.size());
    }
}
