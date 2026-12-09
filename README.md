# Trophies

A PlayStation-inspired trophy system for Minecraft Java 1.21.4 (Fabric).

## Current development milestone

- Press **P** to open the trophy screen.
- Trophy definitions are data-driven in `src/main/resources/data/trophies/trophies.json`.
- Server-side progress detects world joins, block breaking, and player kills.
- Progress is saved separately inside each world's `trophies/progress.json`.
- Unlock notifications are sent to the player.
- Global and individual trophy enable/disable settings are saved in `config/trophies/settings.json`.
- Trophy definitions support simple event goals plus multi-condition **AND / OR** groups.
- English, Arabic, and Simplified Chinese key/title translations are included.

## Build

Requires Java 21.

```bash
gradle build
```

The compiled mod jar is created in `build/libs`.

## Planned

Client/server progress sync, claimable rewards, full custom trophy editor, animated unlock popup, trophy icons, expanded translations, and a larger built-in trophy library.
