# Nightshade Client

Independent modular Minecraft Fabric client for **1.21.11**.

## Foundation in this milestone
- Client entrypoint and Right Shift GUI keybind.
- Dark category-based click GUI.
- Module registry with enable/disable lifecycle hooks.
- Initial module entries: ESP, Tracers, Freecam, Mouse Tweaks.

## Build
Requires JDK 21 and Gradle 8.14.3 or compatible. From this directory run `gradle build` (Windows PowerShell or terminal). Output: `build/libs/nightshade-client-0.1.0.jar`. A GitHub Actions workflow also attempts the build on pushes to the development branch and uploads the JAR as an artifact if successful.

## Status
The GUI and registry are implemented. The four modules are currently registered toggles only. Their actual world rendering, camera detachment and inventory input behavior still require dedicated implementations and in-game testing; this first milestone is not a feature-complete release. The build has not yet been confirmed green.

## Extending
Subclass `Module`, implement `onEnable()` / `onDisable()`, then register the instance in `ModuleManager`.

This is an independent implementation and does not include Meteor source code or branding.
