# SBProVoiceChatMusic

SBProVoiceChatMusic is a Paper 26.3 plugin that plays music to everyone in a
[Simple Voice Chat](https://modrinth.com/plugin/simple-voice-chat) group. Players can paste Spotify, YouTube or
SoundCloud links, search by song name (including searching Spotify), and control everything from a menu.

Based on SimpleVoiceChatMusic 3.1.5 (GavinGoGaming / MrTron, a port of ItzDerock's Fabric mod, with SBPro's API fixes),
rebuilt in the SBPro style.

## Features

- **Spotify links**: songs, albums, playlists, artists (top songs) and `spotify.link` / `spoti.fi` share links.
  Spotify doesn't allow streaming its audio, so each song is found on YouTube Music (or the configured site), picking
  the result whose length matches Spotify's. With API keys it first tries the exact recording by its ISRC code.
  Long playlists/albums are looked up one song at a time just before they play, so they queue instantly.
- **Spotify search**: `/music spotify <name>` or the green menu button shows Spotify results in a menu (needs API keys).
- **Menus**: `/music` opens the music menu (now playing with a live progress bar, pause, skip, stop, loop, shuffle,
  clear, volume, bass boost, seek, search, paste a link, queue). The queue menu lets you play a song next, skip to it
  or remove it. Search results open in a menu too.
- **Playlists**: saved, named song lists that everyone with `voicechat.music.playlist` can browse and play. Players with permission create playlists and
  add songs from the song playing now, search results (right-click), the queue (Q), or any song/link (a Spotify
  album/playlist link saves every song). Saved in `playlists.yml`.
- **Events** (discos, shows): staff start an event, which is a voice chat group where only the hosts can talk and
  control the music. Everyone else joins to listen. Online players get a clickable "join" message. Events survive
  restarts and can loop a playlist (paused while nobody is there).
- **Group rules**: optionally only let permitted players create voice chat groups or talk inside them, so others
  can join and listen. Normal proximity voice chat is never affected.
- Loop (off / song / queue), shuffle, seek, skip-to, remove, queue limit, and YouTube playlist links queue every song.

## Setup

1. **Install.** Put `SBProVoiceChatMusic-1.0.jar` in `plugins/` next to
   [Simple Voice Chat](https://modrinth.com/plugin/simple-voice-chat) (the `voicechat` plugin). Remove the old
   SimpleVoiceChatMusic jar if you had it. Start the server once to create `plugins/SBProVoiceChatMusic/config.yml`,
   then stop it before editing the config.
2. **Give permissions.** Every permission is op-only by default, so players can't use anything until you give it
   to them. A typical setup with LuckPerms:
   ```
   /lp group default permission set voicechat.music true
   /lp group default permission set voicechat.music.play true
   /lp group default permission set voicechat.music.spotify true
   /lp group default permission set voicechat.music.control true
   /lp group default permission set voicechat.music.volume true
   /lp group default permission set voicechat.music.playlist true
   /lp group default permission set voicechat.music.event.join true
   /lp group <rank> permission set voicechat.music.playlist.edit true
   /lp group <rank> permission set voicechat.music.group.create true
   /lp group <rank> permission set voicechat.music.group.speak true
   /lp group <staff> permission set voicechat.music.event.manage true
   /lp group <staff> permission set voicechat.music.playlist.others true
   /lp group <staff> permission set voicechat.music.kill true
   ```
   See [Permissions](#permissions) for what each one does. Players also need Simple Voice Chat's own permissions
   (`voicechat.listen`, `voicechat.speak`, `voicechat.groups`), which everyone has by default.

   This plugin never mutes normal proximity chat. To stop players talking **everywhere** (proximity too) while they can
   still hear, take away Simple Voice Chat's own speak permission and give it back to staff/hosts:
   ```
   /lp group default permission set voicechat.speak false
   /lp group <staff> permission set voicechat.speak true
   ```
3. **Make YouTube work.** Every song, including Spotify songs, is played from YouTube. Hosted servers are usually
   blocked by YouTube, so in `config.yml` set:
   ```yaml
   youtube:
     remote-cipher:
       url: "https://cipher.kikkia.dev/"   # fixes "must find sig function"
       password: ""
     oauth:
       enabled: true                      # fixes "sign in to confirm you're not a bot"
       refresh-token: ""
   ```
   Keep a single `youtube:` section (a second one replaces the first). Start the server. The console shows a
   `google.com/device` link and a code: open it and sign in with a **spare** Google account (a new free Gmail; never
   your main account). The token is saved to the config automatically, so you only do this once. Check the startup log
   for `YouTube: using remote cipher server ...` and `YouTube: OAuth enabled with refresh token`.
4. **Spotify (optional).** Spotify links work without setup. To search Spotify by name:
   1. Log in at https://developer.spotify.com/dashboard (needs Spotify Premium since February 2026).
   2. **Create app**: any name/description, Redirect URI `http://127.0.0.1:8888/callback` (required, unused),
      tick **Web API**, save.
   3. In the app's **Settings**, copy the Client ID and the client secret (**View client secret**).
   4. Paste them into `spotify.client-id` / `spotify.client-secret` and run `/music reload`. Keep the secret private.
5. **Play.** Join a voice chat group (Simple Voice Chat: press `V`, then Groups) and run `/music`. Music plays to
   everyone in the group; each player sets its loudness with the **Music** slider in Simple Voice Chat's settings.
6. **Groups and events.** With the default `groups` settings, only players with `voicechat.music.group.create` can create
   voice chat groups and only players with `voicechat.music.group.speak` can talk inside them. Everyone else can join and
   listen, and proximity chat still works. Set either option to `false` in `config.yml` to turn it off.

   To host an event, for example a disco:
   1. Run `/music event create Disco` (add a password after the name if you want one). This creates a voice chat
      group, puts you in it as the host, and sends everyone with `voicechat.music.event.join` a **[Click to join]** message.
   2. Players join from that message, `/music event join Disco`, the **Events** button in `/music`, or Simple Voice
      Chat's own group list.
   3. Play music as usual (`/music play ...`, playlists). In an event only hosts can talk and play, skip or stop music.
      Others hear the music and the host, and their mic is cut while they're there.
   4. Add co-hosts (a second DJ, for example) with `/music event host <player>`.
   5. End it with `/music event end`. Everyone is removed from the group and the music stops.

   Events are saved in `events.yml` (name, password, hosts, playlist) and come back after restarts until someone
   ends them.

   **Looping playlist events** (for example a Christmas radio that's always on):
   1. Make a playlist, for example `/music playlist create Xmas` and then `/music playlist add Xmas <spotify playlist link>`.
   2. Create the event: `/music event create Christmas`.
   3. Set its playlist: `/music event playlist Christmas Xmas shuffle` (leave out `shuffle` to play in order). You can
      also shift-left-click the event in `/music event` (left-click a playlist for in order, right-click for shuffled).
   4. The playlist plays while anyone is in the event and **pauses when it's empty**. It carries on where it was as
      soon as someone joins, and starts again from the top when it finishes. Songs added to the playlist are picked up
      on the next round. After a restart it starts again when the first person joins.
   5. Hosts can still skip, pause or play extra songs. If a host stops the music completely, it restarts by itself after
      a minute. `/music event playlist Christmas none` turns looping off.

**Troubleshooting:** if songs are found but don't play, check the console error. `must find sig function` means
the cipher URL isn't set or loaded; `sign in to confirm you're not a bot` / `requires login` means OAuth isn't
signed in. The youtube section only loads on a full restart (not `/music reload`). You can ignore MWEB `403` errors.
By default the console only shows one short line per failed song. Set `debug: true` in `config.yml` (then
`/music reload`) to see the music libraries' full messages.

## Permissions

All default to **op**.

| Permission | Allows |
| --- | --- |
| `voicechat.music` | `/music` and the menu |
| `voicechat.music.play` | queueing songs (play, playnext, search results, playing playlists) |
| `voicechat.music.spotify` | Spotify links and Spotify search |
| `voicechat.music.control` | pause, resume, skip, stop, loop, shuffle, clear, remove, seek |
| `voicechat.music.volume` | volume and bass boost |
| `voicechat.music.kill` | `/music kill` |
| `voicechat.music.playlist` | browsing and playing playlists |
| `voicechat.music.playlist.edit` | creating playlists and editing your own (add/remove songs, rename, delete) |
| `voicechat.music.playlist.others` | editing/deleting anyone's playlists, no playlist limit (includes `.edit`) |
| `voicechat.music.group.create` | creating voice chat groups (when `groups.require-create-permission` is true) |
| `voicechat.music.group.speak` | talking inside voice chat groups (when `groups.require-speak-permission` is true) |
| `voicechat.music.event.join` | seeing and joining events |
| `voicechat.music.event.manage` | starting/ending events, adding hosts, always talking/controlling music in events (includes `.join`) |
| `voicechat.music.admin` | `/music reload`, `/music reregister` |
| `voicechat.music.*` | all of the above |

## Commands

Music commands only affect the player's own voice chat group.

- `/music` (alias `/svcmusic`): opens the music menu
- `/music play <song|link>` / `/music playnext <song|link>`: plays a link or the first result for a song name
- `/music search <song>`: search results menu (Spotify if API keys are set, otherwise the default site)
- `/music spotify <song>`: searches Spotify
- `/music skip`, `/music skipto <#>`, `/music pause`, `/music resume`, `/music stop`
- `/music queue`, `/music playing`
- `/music volume <0-max>`, `/music bassboost <0-200>`, `/music loop [off|song|queue]`, `/music shuffle`
- `/music remove <#>`, `/music clear`, `/music seek <m:ss>`
- `/music playlist`: playlists menu. Also `list`, `view <name>`, `play <name>`, `shuffle <name>`
- `/music playlist create <name>`, `delete <name>`, `rename <name> <new name>` (names: 1-24 letters, numbers, `_`, `-`)
- `/music playlist add <name> [song|link]` (no song = the one playing), `remove <name> <#>`, `clear <name>`
- `/music event`: events menu. Also `list`, `join <event>`, `leave`
- `/music event create <name> [password]`, `end [event]`, `host <player> [event]`, `unhost <player> [event]`
- `/music event playlist <event> <playlist|none> [shuffle]`: loop a playlist in an event (hosts/managers)
- `/music kill`: force-stops a broken player (asks you to run it twice)
- `/music reload`, `/music reregister`: reload config.yml / reconnect to Simple Voice Chat

## Configuration

- `config.yml`
  - `default-search`: site used for song names (`youtube-music`, `youtube` or `soundcloud`). SoundCloud loading is
    currently broken in lavaplayer 2.2.7, so failed SoundCloud searches are retried on YouTube Music.
  - `queue.max-size`, `queue.max-volume`
  - `debug`: show the music libraries' full console output (off = clean console)
  - `groups.require-create-permission`, `groups.require-speak-permission`
  - `playlists.max-per-player`, `playlists.max-songs`
  - `spotify.client-id` / `client-secret`: optional for links, needed for Spotify search. Create an app at
    https://developer.spotify.com/dashboard (the owner needs Spotify Premium since February 2026). Without keys,
    album/playlist links only include the songs Spotify's embed page lists (about the first 100).
  - `spotify.resolve-with`, `spotify.match-isrc`, `spotify.max-collection-tracks`, `spotify.search-results`
  - `youtube.*`: clients, remote cipher, OAuth (fix for "sign in to confirm you're not a bot") and poToken, the same
    as SimpleVoiceChatMusic 3.1.5. Changes here need a restart.
- `Messages.java`: all text, colours, menu items and sounds.

Group volume, bass boost and loop settings are kept until the server restarts. Players control the music volume
with the "Music" slider in Simple Voice Chat's settings.

## Building

Use Java 25 and Maven:

`mvn clean package`

The compiled plugin will be created as `target/SBProVoiceChatMusic-1.0.jar`. Requires the `voicechat` plugin.

## Authors

SBPro, with Claude. Original plugin by GavinGoGaming and MrTron, based on ItzDerock's SimpleVoiceChatMusic.
