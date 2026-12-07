# CyberChat

CyberChat is a Paper 26.3 chat plugin for the Cyber network. Players pick a chat colour and a chat tag, and staff
create tags in-game and hand them out as tradeable Tag Notes.

## Features

- **Chat colours**: `/chatcolor` opens a dialog with Bold, Custom and every preset colour (white, gray, dark gray,
  black, red, orange, yellow, lime, green, aqua, dark aqua, blue, purple, pink). Each colour, bold and custom hex
  colours have their own permission, so ranks can unlock more. Every message you send uses your colour.
- **Custom colours**: `/chatcolor <#hex>` (or the Custom button) sets any colour, for example `#00AAFF`.
- **Chat tags**: `/tags` opens a menu of every tag (45 per page, in the order they were made) with Previous | No Tag |
  Next on the bottom row. Tags you don't own are greyed out. Click one to wear it.
- **Tags in chat**: the tag appears wherever `{TAG}` is in the EssentialsX Chat format. With no tag it disappears
  completely, so there are no double spaces.
- **In-game tag editor**: staff create, edit and remove tags with commands. Tag text uses `&` colour codes, for example
  `&aSURVIVAL`.
- **Tag Notes**: `/tags give <player> <tag>` gives a paper Tag Note that can be traded. Clicking it opens a confirm
  menu; confirming uses it up, gives the tag's permission through LuckPerms and wears it. Every note has a unique ID
  and used IDs are saved before the permission is given, so copies only work once.

## Setup

1. **Install.** Put `CyberChat-1.0.jar` in `plugins/` next to EssentialsX Chat and LuckPerms (needed for Tag Notes),
   and restart the server.
2. **Add `{TAG}` to the chat format** in `plugins/Essentials/config.yml`:
   ```yaml
   chat:
     format: '&r{DISPLAYNAME}{TAG} &f»&r {MESSAGE}'
   ```
   Change the space around the tag with `tags.before` / `tags.after` in CyberChat's `config.yml`.
3. **Create tags**, for example `/tags create survival &aSURVIVAL`.
4. **Give permissions.** Everyone can use white chat and `/tags`. Give ranks more colours and tags:
   ```
   /lp group <rank> permission set cyber.chatcolor.aqua true
   /lp group <rank> permission set cyber.chatcolor.bold true
   /lp group <rank> permission set cyber.chatcolor.custom true
   /lp group <rank> permission set cyber.tags.survival true
   ```

## Permissions

| Permission | Allows | Default |
| --- | --- | --- |
| `cyber.chatcolor.command` | `/chatcolor` | everyone |
| `cyber.chatcolor.white` | white chat | everyone |
| `cyber.chatcolor.<colour>` | that preset colour (`gray`, `dark_gray`, `black`, `red`, `orange`, `yellow`, `lime`, `green`, `aqua`, `dark_aqua`, `blue`, `purple`, `pink`) | op |
| `cyber.chatcolor.bold` | bold chat | op |
| `cyber.chatcolor.custom` | custom hex colours | op |
| `cyber.tags.command` | `/tags` | everyone |
| `cyber.tags.<tag>` | wearing that tag | op |
| `cyber.tags.admin` | `/tags create`, `edit`, `remove`, `list` and `reload` | op |
| `cyber.tags.give` | `/tags give` (Tag Notes) | op |

## Commands

- `/chatcolor`: the chat colour menu
- `/chatcolor <#hex>`: set a custom colour
- `/tags`: the tags menu
- `/tags create <name> <tag>`: make a tag, for example `/tags create survival &aSURVIVAL`
- `/tags edit <name> <tag>`: change a tag's text
- `/tags remove <name>` (or `delete`): delete a tag. Everyone wearing it stops wearing it.
- `/tags list`: every tag
- `/tags reload`: reload `tags.yml` and `config.yml`
- `/tags give <player> <name>`: give a Tag Note

## Configuration

- `config.yml`: `tags.before` and `tags.after`, the text added around a tag when `{TAG}` is filled in.
- `tags.yml`: generated. Every tag's name and text.
- `playertags.yml`: generated. The tag each player is wearing.
- `chatcolors.yml`: generated. Each player's colour, custom hex and bold.
- `tagnotes.yml`: generated. Used Tag Note IDs.
- `PlayerChatColor.java`: the preset colours.
- `Messages.java`: all text, menu items, colours and sounds.

## Building

Use Java 25 and Maven:

`mvn clean package`

The compiled plugin will be created as `target/CyberChat-1.0.jar`. Works with EssentialsX Chat and LuckPerms.

## Authors

SBPro, with Claude.
