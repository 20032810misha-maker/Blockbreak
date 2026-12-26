# Nightshade Client

An independent, original client-side utility mod for **Minecraft 1.21.11 (Fabric)**.

Nightshade is being built from scratch. It does not include or depend on Meteor Client.

## Current foundation

- Custom, movable, windowed in-game interface (not fullscreen).
- Adjustable panel transparency, persisted to `config/nightshade.properties`.
- Right Shift opens and closes the interface; Escape closes it.
- Original module registry UI and configuration panel.
- Fabric Loader 0.18.4, Fabric API 0.141.7, Java 21.

## Build

```bash
gradle clean build
```

The distributable JAR is created in `build/libs/`.

## Status

The first milestone focuses on the standalone client shell and UI. Module toggles are currently configuration/UI foundations; individual gameplay modules are implemented and validated in subsequent milestones.

Build workflow: GitHub Actions.
