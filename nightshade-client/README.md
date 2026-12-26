# Nightshade Client

Nightshade Client is a Minecraft Fabric utility client for **Minecraft 1.21.11**, based on the open-source [Meteor Client](https://github.com/MeteorDevelopment/meteor-client).

## Build

The GitHub Actions workflow checks out the pinned Meteor source revision, applies the tracked branding patch in `scripts/brand.py`, and builds the JAR with Java 21.

Open **Actions → Nightshade Meteor build** and download the `nightshade-client-minecraft-1.21.11` artifact.

## Upstream and attribution

- Upstream project: https://github.com/MeteorDevelopment/meteor-client
- Upstream source revision: `48030717dc0d4898a195a713fb048bf597fc5b54`
- Upstream license: GNU General Public License v3.0 (GPL-3.0)
- The core client implementation, module framework, GUI, and many modules are from Meteor Client. Nightshade branding changes are maintained in this repository.

This is a source-based build, not a closed-source binary redistribution. The exact upstream revision and the complete branding patch are identified above and included in this repository. The upstream license text is included as `LICENSE`.

## Compatibility note

For the first build, the internal Fabric mod ID and Meteor resource/mixin namespaces remain unchanged to avoid breaking internal references. Install Nightshade **instead of**, not alongside, the original Meteor Client.

## Planned Nightshade work

- Retain and configure Meteor's existing ESP, Freecam, and Tracers modules.
- Audit Mouse Tweaks compatibility and add it as a separate supported feature if needed.
- Add Nightshade-specific modules and UI changes after the reproducible baseline build succeeds.

## License

This project is distributed under GPL-3.0, in accordance with the upstream Meteor Client code it is based on. See [LICENSE](LICENSE).
