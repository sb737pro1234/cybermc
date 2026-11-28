package me.sbpro.cybervoicechatmusic.audio;

import com.sedmelluq.discord.lavaplayer.player.AudioPlayer;
import com.sedmelluq.discord.lavaplayer.player.event.AudioEventAdapter;
import com.sedmelluq.discord.lavaplayer.tools.FriendlyException;
import com.sedmelluq.discord.lavaplayer.track.AudioTrack;
import com.sedmelluq.discord.lavaplayer.track.AudioTrackEndReason;

import me.sbpro.cybervoicechatmusic.Messages;

/** lavaplayer events for one group: announces songs and moves the queue along. */
final class TrackScheduler extends AudioEventAdapter {

    private final GroupPlayer group;

    TrackScheduler(GroupPlayer group) {
        this.group = group;
    }

    @Override
    public void onTrackStart(AudioPlayer player, AudioTrack track) {
        if (track.getUserData() instanceof QueueEntry entry) {
            group.broadcast(Messages.nowPlaying(entry));
        }
        group.markPlayed();
        group.prefetchNext();
    }

    @Override
    public void onTrackEnd(AudioPlayer player, AudioTrack track, AudioTrackEndReason endReason) {
        // STOPPED / REPLACED / CLEANUP are handled by whoever caused them
        if (endReason.mayStartNext) {
            group.advance(endReason == AudioTrackEndReason.LOAD_FAILED);
        }
    }

    @Override
    public void onTrackException(AudioPlayer player, AudioTrack track, FriendlyException exception) {
        // onTrackEnd (LOAD_FAILED) follows and moves on to the next song
        QueueEntry entry = track.getUserData() instanceof QueueEntry e ? e : null;
        String reason = exception.severity == FriendlyException.Severity.COMMON ? exception.getMessage() : null;
        String title = entry == null ? track.getInfo().title : entry.title();
        group.broadcast(Messages.trackFailed(title, reason));
        group.logFailure(title, exception.getMessage());
    }

    @Override
    public void onTrackStuck(AudioPlayer player, AudioTrack track, long thresholdMs) {
        group.broadcast(Messages.TRACK_STUCK);
        group.skip();
    }
}
