package me.sbpro.cyberstaff.players;

import me.sbpro.cyberstaff.anticheat.FlagSummary;
import me.sbpro.cyberstaff.report.Report;
import me.sbpro.cyberstaff.sus.SusNote;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * "Cheating likelihood" shown in /players: one percentage from SUS notes, reports and anticheat flags.
 *
 * Points:
 *   SUS notes   25 x (confidence / 5) each       (a 5/5 note = 25, a 1/5 note = 5)
 *   Reports     12 per different player who reported them (spam from one player counts once)
 *   Flags        4 per flag, x0.6 if the last flag was over a day ago, x0.3 if over a week
 * Percentage = 1 - e^(-points / 50), so it rises fast at first and never reaches 100%.
 *   e.g. one 5/5 SUS note = 39%, two reporters = 38%, both = 62%, plus 10 recent flags = 83%.
 */
public final class Likelihood {

    private Likelihood() {
    }

    public static int percent(List<SusNote> notes, List<Report> reports, FlagSummary flags) {
        double points = 0;

        for (SusNote note : notes) {
            points += 25.0 * note.confidence() / 5.0;
        }

        long reporters = reports.stream().map(Report::reporterUuid).collect(Collectors.<UUID>toSet()).size();
        points += 12.0 * reporters;

        if (flags != null) {
            Duration since = Duration.between(flags.lastFlag(), Instant.now());
            double recency = since.toDays() < 1 ? 1.0 : since.toDays() < 7 ? 0.6 : 0.3;
            points += 4.0 * flags.total() * recency;
        }

        if (points <= 0) {
            return 0;
        }
        int percent = (int) Math.round(100 * (1 - Math.exp(-points / 50.0)));
        return Math.max(1, Math.min(99, percent));
    }
}
