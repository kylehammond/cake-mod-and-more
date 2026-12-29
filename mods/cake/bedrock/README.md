# Cake Mod for Bedrock

- **Eat cake** (hold the button to keep eating), even when you are not hungry. After 9 whole cakes you are a cake;
  one more and you are yourself again.
- **Use the Grow or Shrink Mushroom** to change size, from 0.25x to 6x. You are given both when you join.
- **Only a cake can be smaller than a normal player.** A small cake who turns back grows to normal size, as soon as
  there is room.
- **You never grow into a block.** Beside a wall you are moved away from it, and in a small space you stop growing.

## Build it (on the Mac)

```sh
python3 build.py
```

This makes `dist/cake.mcaddon`.

## Play it on the Switch 2

1. Copy `dist/cake.mcaddon` to the Windows PC and double-click it. Minecraft opens and imports it.
2. Create a world. Under **Behavior Packs**, activate **Cake Mod**; check **Cake Mod looks** is on under Resource Packs.
3. Turn on multiplayer for the world, and add the player's Microsoft account as a friend.
4. On the Switch 2, join the world from the Friends tab and accept the download.

The PC and the Switch need the same Minecraft version. The Switch needs Nintendo Switch Online and permission for
multiplayer. After changing the mod, raise `version` in both manifests so Minecraft takes the new copy.

## Check in the game (not yet tried)

- [ ] The world opens with no content-log errors (Settings → Creator → Content Log).
- [ ] Both mushrooms are in your inventory, with icons and names.
- [ ] Eating a cake counts slices above the hotbar; holding the button keeps eating.
- [ ] Slice 63 turns you into a cake, seen with third-person view and by the other player. (Shortcut for testing:
      change `CAKES_TO_TRANSFORM` in `rules.js` to 1.)
- [ ] The mushrooms change your size. Does the camera height follow? Does a big size fit through anything?
- [ ] As a person, the Shrink Mushroom stops at normal size.
- [ ] As a small cake, stand against a wall and grow: you are moved off the wall, and not hurt.
- [ ] As a small cake in a hole one block big, growing stops at 0.5x.
- [ ] Turn back while small: you grow to normal by yourself.
- [ ] Size and shape survive dying and rejoining.

## How it works

| File | What it does |
| --- | --- |
| `behavior_pack/scripts/main.js` | Start here: eating, mushrooms, joining. |
| `behavior_pack/scripts/rules.js` | The numbers and rules, testable without the game. |
| `test/` | Runs the rules, and all of `main.js`, in a tiny pretend Minecraft. |
| `build.py` | Adds sizes and the cake look to Mojang's player files, and zips the add-on. |
| `resource_pack/models/entity/cake.geo.json` | The cake's shape, painted with the game's own cake textures. |
