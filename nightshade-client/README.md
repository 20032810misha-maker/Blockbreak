# Nightshade Client

Independent modular Minecraft Fabric client for **1.21.11**.

## Foundation in this milestone
- Client entrypoint and Right Shift GUI keybind.
- Dark category-based click GUI.
- Module registry with enable/disable lifecycle hooks.
- Initial module entries: ESP, Tracers, Freecam, Mouse Tweaks.

## Build
Requires JDK 21. From this directory run `gradlew.bat build` on Windows or `./gradlew build` elsewhere. Output: `build/libs/nightshade-client-0.1.0.jar`.

## Status
The GUI and registry are implemented. The four modules are currently registered toggles only. Their actual world rendering, camera detachment and inventory input behavior still require dedicated implementations and in-game testing; this first commit is not a feature-complete release.

## Extending
Subclass `Module`, implement `onEnable()` / `onDisable()`, then register the instance in `ModuleManager`.

This is an independent implementation and does not include Meteor source code or branding.
