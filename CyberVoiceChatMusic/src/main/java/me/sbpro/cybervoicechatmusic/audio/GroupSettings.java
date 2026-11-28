package me.sbpro.cybervoicechatmusic.audio;

/** Per voice chat group settings. Kept while the server runs, even when the music stops. */
public final class GroupSettings {

    public volatile int volume = 100;
    public volatile int bassBoost = 0;
    public volatile LoopMode loop = LoopMode.OFF;
}
