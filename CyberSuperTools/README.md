# CyberSuperTools

CyberSuperTools is a Paper 26.3 plugin that adds netherite super tools: pickaxes and shovels that mine 3x3, an axe
that fells whole trees, and a hoe that harvests and replants crops.

## Features

- **Super Pickaxe / Super Shovel**: break a 3x3 square around the block you mine, facing the way you're looking
  (looking up or down mines a flat square). Comes in a Silk Touch and a Fortune III version. Bedrock and end portal
  frames are never broken, and protection plugins can block each extra block.
- **Super Axe**: breaks every connected log of a tree at once (up to 512). Fortune III and Sharpness V.
- **Super Hoe**: harvests fully grown wheat, carrots, potatoes and beetroot and replants them using seeds from the
  drops. Crops that aren't fully grown can't be broken with it. Fortune III.
- **All tools** have Efficiency V, Unbreaking V and Mending, and a purple name and description.
- **Can't be faked**: tools are marked with hidden item data, so renaming a normal netherite tool doesn't make it
  a super tool.

## Setup

1. **Install.** Put `CyberSuperTools.jar` in `plugins/` and restart the server.
2. **Hand them out** with `/supertools give <player> <tool>`, for example from a crate, kit or shop reward command.
   Only ops can run it by default.

## Permissions

| Permission | Allows |
| --- | --- |
| `cyber.supertools.admin` | `/supertools` (op by default) |

Using a super tool needs no permission.

## Commands

- `/supertools give <player> <tool>`: give a super tool. Tool IDs:
  - `pickaxe_silk`, `pickaxe_fortune`
  - `shovel_silk`, `shovel_fortune`
  - `axe`
  - `hoe`

## Configuration

There is no config file.

- `SuperToolType.java`: tool names, descriptions and materials.
- `SuperToolManager.java`: enchantments.
- `Messages.java`: all text and colours.

## Building

Use Java 25 and Maven:

`mvn clean package`

The compiled plugin will be created as `target/CyberSuperTools.jar`.

## Authors

SBPro, with Claude.
