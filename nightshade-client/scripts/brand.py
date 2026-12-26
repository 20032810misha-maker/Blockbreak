#!/usr/bin/env python3
"""Apply the small, auditable Nightshade branding patch to pinned Meteor source."""
import json
import pathlib
import sys

root = pathlib.Path(sys.argv[1]).resolve()
props = root / "gradle.properties"
text = props.read_text(encoding="utf-8")
lines = [line for line in text.splitlines() if not line.startswith("archives_base_name=")]
lines.append("archives_base_name=nightshade-client")
props.write_text("\n".join(lines) + "\n", encoding="utf-8")

settings = root / "settings.gradle.kts"
settings_text = settings.read_text(encoding="utf-8")
settings_text = settings_text.replace('rootProject.name = "meteor-client"', 'rootProject.name = "nightshade-client"')
settings.write_text(settings_text, encoding="utf-8")

mod_file = root / "src/main/resources/fabric.mod.json"
mod = json.loads(mod_file.read_text(encoding="utf-8"))
mod["name"] = "Nightshade Client"
mod["description"] = "Nightshade Client, based on Meteor Client. Minecraft 1.21.11."
mod["contact"] = {
    **mod.get("contact", {}),
    "homepage": "https://github.com/20032810misha-maker/Blockbreak/tree/nightshade-meteor-1.21.11",
    "issues": "https://github.com/20032810misha-maker/Blockbreak/issues",
    "sources": "https://github.com/20032810misha-maker/Blockbreak/tree/nightshade-meteor-1.21.11",
}
mod.setdefault("custom", {})["meteor-client:color"] = "157,78,221"
mod_file.write_text(json.dumps(mod, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

print("Nightshade branding applied. Internal mod id and Meteor namespaces are intentionally preserved for compatibility.")
