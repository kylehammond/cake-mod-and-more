#!/usr/bin/env python3
"""Builds dist/cake.mcaddon, the one file to open on the Windows PC.

Minecraft only lets an add-on change the player by replacing the whole player file, so this downloads Mojang's
own copies (not stored in git), adds our few lines, and zips everything up. When Minecraft updates, change VANILLA.
"""
import json, re, urllib.request, zipfile
from pathlib import Path

VANILLA = "v1.26.70.3"  # a tag of github.com/Mojang/bedrock-samples
HERE = Path(__file__).parent


def vanilla(path):
    cache = HERE / ".vanilla" / VANILLA / path
    if not cache.exists():
        cache.parent.mkdir(parents=True, exist_ok=True)
        url = f"https://raw.githubusercontent.com/Mojang/bedrock-samples/{VANILLA}/{path}"
        cache.write_bytes(urllib.request.urlopen(url, timeout=30).read())
    return json.loads(re.sub(r"(?m)^\s*//.*$", "", cache.read_text(encoding="utf-8-sig")))


def sizes():
    rules = (HERE / "behavior_pack/scripts/rules.js").read_text()
    return json.loads(re.search(r"SIZES = (\[[^\]]*\])", rules).group(1))


def server_player():
    """Adds the "am I a cake" switch, and one group and event for each size."""
    player = vanilla("behavior_pack/entities/player.json")
    entity = player["minecraft:entity"]
    entity["description"].setdefault("properties", {})["cakemod:is_cake"] = {"type": "bool", "default": False, "client_sync": True}
    names = [f"cakemod:size_{i}" for i in range(len(sizes()))]
    for name, value in zip(names, sizes()):
        entity["component_groups"][name] = {"minecraft:scale": {"value": value}}
        entity["events"][name] = {"remove": {"component_groups": [n for n in names if n != name]},
                                  "add": {"component_groups": [name]}}
    return player


def client_player():
    """Draws the cake instead of the person when the switch is on."""
    player = vanilla("resource_pack/entity/player.entity.json")
    d = player["minecraft:client_entity"]["description"]
    cake = "query.property('cakemod:is_cake')"
    d["geometry"]["cakemod"] = "geometry.cakemod.cake"
    for side in ("top", "side", "bottom"):
        d["textures"][f"cake_{side}"] = f"textures/blocks/cake_{side}"
    controllers = []
    for entry in d["render_controllers"]:
        (name, when), = entry.items()
        # The little face on maps stays; every body, arm and spectator view is hidden while you are a cake.
        controllers.append({name: when if name.endswith(".map") else f"({when}) && !{cake}"})
    for side in ("top", "side", "bottom"):
        controllers.append({f"controller.render.cakemod.{side}": f"!variable.is_first_person && !variable.map_face_icon && {cake}"})
    d["render_controllers"] = controllers
    return player


def build():
    out = HERE / "dist" / "cake.mcaddon"
    out.parent.mkdir(exist_ok=True)
    generated = {"behavior_pack/entities/player.json": server_player(),
                 "resource_pack/entity/player.entity.json": client_player()}
    with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as z:
        for pack in ("behavior_pack", "resource_pack"):
            for f in sorted((HERE / pack).rglob("*")):
                if f.is_file() and not f.name.startswith("."):
                    z.write(f, f.relative_to(HERE).as_posix())
        for name, data in generated.items():
            z.writestr(name, json.dumps(data, indent=2))
    print(f"Built {out}")


if __name__ == "__main__":
    build()
