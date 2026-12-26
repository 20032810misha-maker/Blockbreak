# Nightshade Client 0.2.0

Independent modular Minecraft Fabric client for **1.21.11**.

## Implemented
- Dark category-based Click GUI, opened with Right Shift.
- Module registry with enable/disable lifecycle.
- ESP: 3D player bounding-box outlines.
- Tracers: camera-to-player lines.
- 128-block render range; self excluded.
- Freecam and Mouse Tweaks are still UI-only placeholders.

## Build
JDK 21, Gradle 8.14+ and Fabric Loader 0.18.1. Run `gradle build` in this directory. Output: `build/libs/nightshade-client-0.2.0.jar`.

## Controls
- Right Shift: open/close Click GUI.
- Click a category to switch lists.
- Click a module row to toggle it.

This is an independent implementation. It does not include Meteor source code or branding.
