# Trophies

A PlayStation-inspired trophy system for Minecraft Java 1.21.4 (Fabric).

## Current development milestone

- Press **P** to open the trophy screen.
- Built-in trophy definitions are loaded from `data/trophies/trophies.json`.
- Server-side progress detects world joins, block breaking, and player kills.
- Progress is saved separately inside each world's `trophies/progress.json`.
- Unlock notifications are sent to the player.
- English, Arabic, and Simplified Chinese key/title translations are included.

## Build

Requires Java 21.

```bash
gradle build
```

The compiled mod jar is created in `build/libs`.

## Planned

Claimable rewards, full custom trophy editor, AND/OR condition builder, configurable settings, animated trophy popup, icons, and expanded translations.
