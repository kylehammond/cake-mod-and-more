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


def rule(name):
    """Reads a list or table out of rules.js, so the numbers are only written down once."""
    rules = (HERE / "behavior_pack/scripts/rules.js").read_text()
    return json.loads(re.search(rf"{name} = (.*?);", rules, re.S).group(1))


# The wobble: numbers the game works out on every frame, for animations/cake.animation.json to use.
# It is a spring, the same as in the Java version (JigglyPlayerMixin.java and CakeRendering.java explain how it works).
WOBBLE = [
    # Moving up or down pulls the cake tall. On landing the spring overshoots, which is the squash.
    "v.cakemod_time = math.min(query.delta_time, 0.05);",
    "v.cakemod_target = query.is_on_ground ? 0.0 : math.min(math.abs(query.vertical_speed) * 0.05, 0.4);",
    "v.cakemod_speed = v.cakemod_speed + ((v.cakemod_target - v.cakemod_stretch) * 180.0 - v.cakemod_speed * 6.0) * v.cakemod_time;",
    "v.cakemod_stretch = math.clamp(v.cakemod_stretch + v.cakemod_speed * v.cakemod_time, -0.4, 0.5);",
    # Walking: hop and waddle.
    "v.cakemod_walk = math.clamp(query.modified_move_speed, 0.0, 1.0);",
    "v.cakemod_swing = math.sin(query.modified_distance_moved * 38.17);",
    "v.cakemod_hop = math.abs(v.cakemod_swing) * v.cakemod_walk;",
    "v.cakemod_tilt = v.cakemod_swing * v.cakemod_walk * 12.0;",
    # Standing still: breathe.
    "v.cakemod_breath = math.sin(query.life_time * 137.0) * 0.04 * (1.0 - v.cakemod_walk);",
    "v.cakemod_tall = 1.0 + v.cakemod_stretch + v.cakemod_hop * 0.3 - v.cakemod_walk * 0.15 + v.cakemod_breath;",
    # Taller means thinner. Never much wider, or it would poke into walls.
    "v.cakemod_wide = math.min(1.0 / math.sqrt(v.cakemod_tall), 1.08);",
]


def server_player():
    """Adds the "am I a cake" switch, and a group and event for each size and each shape of body."""
    player = vanilla("behavior_pack/entities/player.json")
    entity = player["minecraft:entity"]
    entity["description"].setdefault("properties", {})["cakemod:is_cake"] = {"type": "bool", "default": False, "client_sync": True}
    add_choices(entity, {f"cakemod:size_{i}": {"minecraft:scale": {"value": v}} for i, v in enumerate(rule("SIZES"))})
    add_choices(entity, {f"cakemod:{shape}": {"minecraft:collision_box": body} for shape, body in rule("BODIES").items()})
    return player


def add_choices(entity, choices):
    """One group and one event for each choice. The event switches its own group on and the others off."""
    for name, components in choices.items():
        entity["component_groups"][name] = components
        entity["events"][name] = {"remove": {"component_groups": [n for n in choices if n != name]},
                                  "add": {"component_groups": [name]}}


def client_player():
    """Draws the cake instead of the person when the switch is on."""
    player = vanilla("resource_pack/entity/player.entity.json")
    d = player["minecraft:client_entity"]["description"]
    cake = "query.property('cakemod:is_cake')"
    d["geometry"]["cakemod"] = "geometry.cakemod.cake"
    for side in ("top", "side", "bottom"):
        d["textures"][f"cake_{side}"] = f"textures/blocks/cake_{side}"
    d["animations"]["cakemod_cake"] = "animation.cakemod.cake"
    d["scripts"]["animate"].append({"cakemod_cake": cake})
    d["scripts"]["initialize"] += ["v.cakemod_stretch = 0.0;", "v.cakemod_speed = 0.0;"]
    d["scripts"]["pre_animation"] += WOBBLE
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
