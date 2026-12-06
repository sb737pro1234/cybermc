package me.sbpro.voicechatmusic;

/** Permission nodes (declared in plugin.yml). */
public final class Permissions {

    private Permissions() {}

    /** /music and the menu. */
    public static final String USE = "voicechat.music";
    /** Queue songs: play, playnext, search results. */
    public static final String PLAY = "voicechat.music.play";
    /** Spotify links and Spotify search. */
    public static final String SPOTIFY = "voicechat.music.spotify";
    /** Pause, resume, skip, stop, loop, shuffle, clear, remove, seek. */
    public static final String CONTROL = "voicechat.music.control";
    /** Volume and bass boost. */
    public static final String VOLUME = "voicechat.music.volume";
    /** /music kill. */
    public static final String KILL = "voicechat.music.kill";
    /** View and play playlists. */
    public static final String PLAYLIST = "voicechat.music.playlist";
    /** Create playlists and edit your own (add/remove songs, rename, delete). */
    public static final String PLAYLIST_EDIT = "voicechat.music.playlist.edit";
    /** Edit and delete anyone's playlists, and ignore the playlist limit. */
    public static final String PLAYLIST_OTHERS = "voicechat.music.playlist.others";
    /** Create normal voice chat groups (when groups.require-create-permission is on). */
    public static final String GROUP_CREATE = "voicechat.music.group.create";
    /** Talk inside normal voice chat groups (when groups.require-speak-permission is on). Proximity chat is unaffected. */
    public static final String GROUP_SPEAK = "voicechat.music.group.speak";
    /** See and join events. */
    public static final String EVENT_JOIN = "voicechat.music.event.join";
    /** Start and end events, add hosts; can always talk and control music in events. */
    public static final String EVENT_MANAGE = "voicechat.music.event.manage";
    /** /music reload, /music reregister. */
    public static final String ADMIN = "voicechat.music.admin";
}
