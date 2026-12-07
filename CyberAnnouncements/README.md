# CyberAnnouncements

CyberAnnouncements is a Paper 26.3 plugin that sends timed chat announcements and lets staff and media ranks make
big on-screen announcements, such as a new livestream or video.

## Features

- **Timed announcements**: a list of messages from `announcements.yml`, sent one after another every 15 minutes
  (configurable). The first one is sent one full interval after startup. Supports `&` colour codes and hex colours.
- **Staff announcements**: `/announce <message>` shows a title to everyone, broadcasts the message in chat and locks
  chat for 5 seconds so it can't be buried.
- **Media announcements**: `/livestream <link>` and `/content <link>` show "<player> IS STREAMING" / "HAS UPLOADED"
  as a title with the link, and broadcast a clickable link in chat. Links without `https://` are fixed
  automatically, and anything that isn't a web link is refused. Chat is locked for 5 seconds too.
- **Chat lock**: while chat is locked, messages are blocked with a notice. Everyone is told when chat unlocks. A new
  announcement during a lock restarts the 5 seconds.

## Setup

1. **Install.** Put `CyberAnnouncements-1.0.jar` in `plugins/` and start the server once to create
   `plugins/CyberAnnouncements/announcements.yml`.
2. **Write your announcements.** Edit `announcements.yml` (see [Configuration](#configuration)), then run
   `/announcements reload`.
3. **Give permissions.** Everything is op-only by default:
   ```
   /lp group <staff> permission set cyber.announce true
   /lp group <media> permission set cyber.media.announce true
   /lp group <admin> permission set cyber.announcements.admin true
   ```

## Permissions

All default to **op**.

| Permission | Allows |
| --- | --- |
| `cyber.announce` | `/announce` |
| `cyber.media.announce` | `/livestream` and `/content` (for media ranks) |
| `cyber.announcements.admin` | `/announcements reload` |

## Commands

- `/announce <message>`: title + chat broadcast to everyone, then a 5 second chat lock
- `/livestream <link>` (aliases `/stream`, `/livestreamannounce`, `/announcelivestream`): announce a livestream
- `/content <link>` (aliases `/video`, `/short`, `/contentannounce`, `/announcecontent`): announce a new video or short
- `/announcements reload`: reload `announcements.yml` and restart the rotation from the first message

## Configuration

- `announcements.yml`
  - `interval`: seconds between timed announcements (default `900`, 15 minutes)
  - `announcements`: the messages, sent in order and then repeated. Use `&` colour codes (`&e&l`) and hex colours.
- `ChatLockManager.java`: `LOCK_MILLIS`, the chat lock length (5 seconds).
- `Messages.java`: all text and colours, including the announcement titles.

## Building

Use Java 25 and Maven:

`mvn clean package`

The compiled plugin will be created as `target/CyberAnnouncements-1.0.jar`.

## Authors

SBPro, with Claude.
