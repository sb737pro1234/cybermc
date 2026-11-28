package me.sbpro.cybervoicechatmusic;

/** Permission nodes (declared in plugin.yml). */
public final class Permissions {

    private Permissions() {}

    /** /music and the menu. */
    public static final String USE = "cyber.music";
    /** Queue songs: play, playnext, search results. */
    public static final String PLAY = "cyber.music.play";
    /** Spotify links and Spotify search. */
    public static final String SPOTIFY = "cyber.music.spotify";
    /** Pause, resume, skip, stop, loop, shuffle, clear, remove, seek. */
    public static final String CONTROL = "cyber.music.control";
    /** Volume and bass boost. */
    public static final String VOLUME = "cyber.music.volume";
    /** /music kill. */
    public static final String KILL = "cyber.music.kill";
    /** View and play playlists. */
    public static final String PLAYLIST = "cyber.music.playlist";
    /** Create playlists and edit your own (add/remove songs, rename, delete). */
    public static final String PLAYLIST_EDIT = "cyber.music.playlist.edit";
    /** Edit and delete anyone's playlists, and ignore the playlist limit. */
    public static final String PLAYLIST_OTHERS = "cyber.music.playlist.others";
    /** Create normal voice chat groups (when groups.require-create-permission is on). */
    public static final String GROUP_CREATE = "cyber.music.group.create";
    /** Talk inside normal voice chat groups (when groups.require-speak-permission is on). Proximity chat is unaffected. */
    public static final String GROUP_SPEAK = "cyber.music.group.speak";
    /** See and join events. */
    public static final String EVENT_JOIN = "cyber.music.event.join";
    /** Start and end events, add hosts; can always talk and control music in events. */
    public static final String EVENT_MANAGE = "cyber.music.event.manage";
    /** /music reload, /music reregister. */
    public static final String ADMIN = "cyber.music.admin";
}
