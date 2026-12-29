# Boing

The smallest useful mod: **use a stick and you bounce into the air.** Start here if you have never seen a mod before.

## The one idea

Nearly every mod says the same thing to Minecraft:

> **When** something happens, **do** this.

Here it is "when a player uses an item: if it is a stick, push them up".

## The files that matter

A mod needs only two files: one that says **what it is**, and one that says **what it does**.

| | Java | Bedrock |
| --- | --- | --- |
| What it is | [`fabric.mod.json`](java/src/main/resources/fabric.mod.json) | [`manifest.json`](bedrock/behavior_pack/manifest.json) |
| What it does | [`Boing.java`](java/src/main/java/com/boing/Boing.java) | [`main.js`](bedrock/behavior_pack/scripts/main.js) |

Everything else only turns those two files into something Minecraft can open.

## Try it

**Java:** in `java/`, run `./mc runClient`. Make a Creative world, hold a stick, look at the sky and right-click.
(It needs Java 25; see the [Cake readme](../cake/README.md#run-it).)

**Bedrock:** in `bedrock/`, run `python3 build.py`, then open `dist/boing.mcaddon` on the Windows PC and turn on **Boing**
under Behavior Packs in your world. Not yet tried in the game.

## Change it

Change one thing, start the game again, and see what happens.

1. Bounce higher: change `POWER`.
2. Use another item: change `Items.STICK` (Java) or `"minecraft:stick"` (Bedrock) to a feather.
3. Go forwards: change one of the zeros in the push.
4. Bounce in mid-air: remove the "on ground" check. Now you can fly!

Ready for more? The [Cake mod](../cake/README.md) adds keys, saved data, drawing and animation.

## Words

- **Event**: something that happens in the game that a mod can wait for, like using an item.
- **Entrypoint**: the place in your code where Minecraft starts.
- **UUID**: the long number in `manifest.json`. It is the add-on's fingerprint, so no two may be the same.
