# Nightshade Client

An independent, original client-side utility mod for **Minecraft 1.21.11 (Fabric)**.

Nightshade is built from scratch and has **no Meteor code or runtime dependency**.

## Implemented in the current alpha

- Custom movable, windowed in-game interface; it does not cover the full screen.
- Adjustable window opacity, saved to `config/nightshade.properties`.
- Right Shift opens the menu; Escape closes it.
- Original ESP boxes for other players and player tracers, rendered through Fabric's 1.21.11 world-render events.
- AutoEat: selects food from the hotbar and holds use when hunger is low.
- AutoTool: selects the most effective hotbar tool while mining and restores the previous slot.
- Persistent settings for implemented modules.

## Planned modules

Freecam, X-Ray, Flight, Speed, and the remaining HUD/configuration features are visible as planned modules but are not active yet.

## Build

Requires Java 21 and Gradle 9.2.1 or newer.

```bash
gradle clean build
```

The JAR is created in `build/libs/`. GitHub Actions builds and uploads the JAR for every push to `nightshade-client`.

## Current version

`0.1.0-alpha`
