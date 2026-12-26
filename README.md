# Nightshade Client

An independent, original client-side utility mod for **Minecraft 1.21.11 (Fabric)**.

Nightshade is built from scratch and has **no Meteor code or runtime dependency**. Meteor was consulted only as a reference for common UX patterns such as target filters, render colors, and block selection.

## Implemented in the current alpha

- Custom movable, windowed in-game interface with a left navigation rail, module categories, module cards, and a details panel.
- Window opacity is adjustable and saved to `config/nightshade.properties`.
- Right Shift opens the menu; Escape closes it.
- Player ESP boxes and configurable player tracers.
- Mob ESP can be enabled separately.
- Block ESP scans nearby loaded world blocks for selected ores: diamond, ancient debris, emerald, gold, iron, coal, lapis, and redstone.
- Separate configurable highlight colors for players, mobs, and blocks, selected from an in-client palette.
- AutoEat: selects food from the hotbar and holds use when hunger is low.
- AutoTool: selects the most effective hotbar tool while mining and restores the previous slot.
- Persistent settings for implemented modules.

## Planned modules

Freecam, Flight, Speed, and the remaining HUD, themes, profiles, and configuration features are still under development. Their cards are marked as unavailable until implemented.

## Notes

- Block ESP performs a bounded scan around the player to avoid unbounded world iteration.
- This alpha has passed the automated Java/Gradle build. Rendering and gameplay behavior still require in-game verification on the target Minecraft installation.

## Build

Requires Java 21 and Gradle 9.2.1 or newer.

```bash
gradle clean build
```

The JAR is created in `build/libs/`. GitHub Actions builds and uploads the JAR for every push to `nightshade-client`.

## Current version

`0.1.0-alpha`
