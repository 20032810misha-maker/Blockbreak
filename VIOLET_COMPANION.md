# Violet Companion (prototype)

A client-side companion prototype for Minecraft 1.21.11 + Fabric + Meteor Client.

## Current behavior

- Enable **Violet Companion** in the Block Break category.
- Emits a small orbiting violet portal-particle cluster and an end-rod center spark.
- **follow** moves the effect around the local player.
- **sit** freezes its current visual position.
- **orbit-radius** and **height** tune its position.
- **particles-per-tick** controls the amount of orbit particles (0-4).

This first milestone is intentionally a particle-based visual prototype. It is **not yet a custom animated 3D player model**, does not create a server entity, and does not include pathfinding, collision, dialogue, or persistent companion state. Those require a separate renderer/model and interaction implementation.

## Build

Requires Java 21. The GitHub Actions workflow builds with Gradle and uploads the JAR as the `blockbreak-addon` artifact.

```bash
gradle build --no-daemon
```

The built addon JAR is written to `build/libs/`.
