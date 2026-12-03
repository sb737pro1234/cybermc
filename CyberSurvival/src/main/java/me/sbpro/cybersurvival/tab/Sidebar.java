package me.sbpro.cybersurvival.tab;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import io.papermc.paper.scoreboard.numbers.NumberFormat;
import net.kyori.adventure.text.Component;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

/**
 * One player's own scoreboard: the sidebar (when shown) and a team per online player for nametags.
 * Sidebar lines are scores with a custom name (any text, even repeated blank lines) and hidden numbers.
 */
final class Sidebar {

    private static final String OBJECTIVE = "cybersidebar";
    private static final String TEAM_PREFIX = "cyber_";

    private final Scoreboard scoreboard = Bukkit.getScoreboardManager().getNewScoreboard();
    private Objective objective;
    private Component[] lines = new Component[0];
    private Component title;

    /** Makes this the player's scoreboard (does nothing if it already is). */
    void show(Player player) {
        if (player.getScoreboard() != scoreboard) player.setScoreboard(scoreboard);
    }

    boolean isShown(Player player) {
        return player.getScoreboard() == scoreboard;
    }

    /** Shows the sidebar with this title and these lines, only sending what changed. */
    void sidebar(Component newTitle, List<Component> newLines) {
        if (objective == null || lines.length != newLines.size()) {
            hideSidebar();
            objective = scoreboard.registerNewObjective(OBJECTIVE, Criteria.DUMMY, newTitle);
            objective.numberFormat(NumberFormat.blank());
            objective.setDisplaySlot(DisplaySlot.SIDEBAR);
            title = newTitle;
            lines = new Component[newLines.size()];
            // Top line has the highest score
            for (int line = 0; line < lines.length; line++) {
                objective.getScore(entry(line)).setScore(lines.length - line);
            }
        }

        if (!newTitle.equals(title)) {
            title = newTitle;
            objective.displayName(newTitle);
        }
        for (int line = 0; line < lines.length; line++) {
            Component text = newLines.get(line);
            if (text.equals(lines[line])) continue;
            lines[line] = text;
            objective.getScore(entry(line)).customName(text);
        }
    }

    void hideSidebar() {
        if (objective == null) return;
        objective.unregister();
        objective = null;
        lines = new Component[0];
    }

    /** Sets {@code target}'s nametag as this board's owner sees it. */
    void nametag(Player target, TabNames.Names names) {
        String teamName = TEAM_PREFIX + target.getName();
        Team team = scoreboard.getTeam(teamName);
        if (team == null) {
            team = scoreboard.registerNewTeam(teamName);
            team.addEntry(target.getName());
        }
        if (!names.tagPrefix().equals(team.prefix())) team.prefix(names.tagPrefix());
        if (!names.tagSuffix().equals(team.suffix())) team.suffix(names.tagSuffix());
        if (!team.hasColor() || team.color() != names.tagColour()) team.color(names.tagColour());
    }

    /** Removes nametag teams of players who are no longer online. */
    void removeNametagsExcept(Set<String> online) {
        Set<Team> stale = new HashSet<>();
        for (Team team : scoreboard.getTeams()) {
            if (team.getName().startsWith(TEAM_PREFIX) && !online.contains(team.getName().substring(TEAM_PREFIX.length()))) {
                stale.add(team);
            }
        }
        stale.forEach(Team::unregister);
    }

    /** A unique entry name per line that can't be a player name. */
    private static String entry(int line) {
        return "§" + Integer.toHexString(line);
    }
}
