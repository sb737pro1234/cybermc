# CyberVoidGen

CyberVoidGen is a Paper 26.3 world generator that makes empty void worlds. It's used for the hub and any other
world that should start completely empty.

## Features

- **Empty worlds**: no terrain, caves, structures or mobs from generation. Every chunk is air.
- **Spawn block**: a single bedrock block at `0, 0, 0`, and new players spawn on top of it. After the world is created,
  a spawn changed with `/setworldspawn` is kept.
- **Jungle biome everywhere**, so grass and leaves you place look bright and green.
- Loads at `STARTUP`, so the generator is ready before the default worlds load.

## Setup

1. **Install.** Put `CyberVoidGen-1.0.jar` in `plugins/` and restart the server.
2. **Create a void world** with Multiverse-Core:
   ```
   /mv create <world> normal -g CyberVoidGen
   ```
   Or, for a default world (for example the hub's main world), add this to `bukkit.yml` before the world is first
   generated:
   ```yaml
   worlds:
     world:
       generator: CyberVoidGen
   ```
3. **Build** on the bedrock block at `0, 0, 0`, then set the real spawn with `/setworldspawn` if you want it
   somewhere else.

The generator only affects chunks that haven't been generated yet. Existing worlds keep the terrain they already have.

## Permissions

None.

## Commands

None.

## Configuration

There is no config file. The spawn block (`SPAWN_X/Y/Z`, `SPAWN_BLOCK`) and the biome are constants at the top of
`generation/VoidChunkGenerator.java`.

## Building

Use Java 25 and Maven:

`mvn clean package`

The compiled plugin will be created as `target/CyberVoidGen-1.0.jar`.

## Authors

SBPro, with Claude.
