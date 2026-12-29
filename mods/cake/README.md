# Cake Mod

A small Minecraft: Java Edition mod, written to be read by first-time modders. Never seen a mod before? Look at
[Boing](../boing/README.md) first.

![A player who has turned into a cake](docs/cake.png)

## What it does

- Eat **9 whole cakes** and you turn into a cake.
- Eat **one more whole cake** and you turn back to normal. One more again and you are a cake again, and so on.
- Hold **R** to get bigger and **L** to get smaller.
- Only a cake can shrink below normal size. You keep your size when you turn back into a person.
- The cake is alive: it hops and waddles when you walk, stretches when you jump, and squashes when you land.
- You never grow into a block. Beside a wall you are moved away from it, and in a small space you stop growing.

Three things worth knowing:

- A whole cake is 7 slices, one per right-click, so the first change takes 63 clicks. Slices from different cakes add up.
- The mod lets you eat cake even when your hunger bar is full. Otherwise 9 whole cakes would be very hard to reach.
- Minecraft normally uses L for the Advancements screen. The mod unbinds that so L is free. You can give Advancements another key in Options > Controls > Key Binds, and rebind R and L there too.

Built for Minecraft **26.4.1** with the **Fabric** mod loader.

## Run it

This page is about the **Java** version. The Bedrock version (Switch, phones, Windows) is in [`bedrock/`](bedrock/README.md).

From the `java/` folder, in Terminal:

```sh
./mc runClient
```

That builds the mod and opens a test copy of Minecraft with it loaded. The first run downloads a lot and is slow. The test copy keeps its worlds and settings in `run/`, apart from your real game, and signs you in as a made-up offline player.

To try the mod quickly: make a Creative world, put a cake on the ground, right-click until it is gone, repeat until you have finished 9 cakes, then press **F5** to see yourself from outside.

| Command | What it does |
| --- | --- |
| `./mc runClient` | Start Minecraft with the mod |
| `./mc build` | Build the mod file into `build/libs/cake-mod-1.0.0.jar` |
| `./mc runClientGameTest` | Watch a robot play the mod and check the rules (about 2 minutes) |
| `./mc genSources` | Decompile Minecraft so your editor can show you its code |

`./mc` is a small script that runs Gradle, the build tool. On this Mac it uses a copy of Java 25 unpacked into `.jdk/`. That folder is not stored in git, so on another computer install Java 25 first (for example from <https://aws.amazon.com/corretto/>) and `./mc` will use that.

## Put it in your real game

1. Install Fabric Loader for Minecraft 26.4.1 with the installer from <https://fabricmc.net/use/>.
2. Download Fabric API for 26.4.1 from <https://modrinth.com/mod/fabric-api>.
3. Run `./mc build`.
4. Copy the Fabric API jar and `build/libs/cake-mod-1.0.0.jar` (not the `-sources` one) into `~/Library/Application Support/minecraft/mods/`.
5. Start Minecraft and pick the Fabric profile in the launcher.

To play with friends, the server and every player need the mod.

## How it works

### Two halves: client and server

Minecraft is always two programs talking to each other, even in single player:

- The **server** owns the truth: where things are, how many cakes you have eaten, how big you are.
- The **client** shows the picture and reads your keyboard and mouse.

That split decides where every piece of this mod lives:

| Folder | Runs on | Holds |
| --- | --- | --- |
| `java/src/main` | server and client | the rules: counting cakes, changing size |
| `java/src/client` | client only | keys and drawing |

### Tour of the code

Read the files in this order. Each one starts with a comment explaining what it is for.

| File | What you learn |
| --- | --- |
| `java/src/main/resources/fabric.mod.json` | The mod's ID card. Tells Fabric the mod's name and which classes to start. |
| `java/src/main/java/com/cakemod/CakeMod.java` | The starting point. Registers everything the mod adds. |
| `java/src/main/java/com/cakemod/CakeState.java` | The cake counter, and how to save your own data on a player. |
| `java/src/main/java/com/cakemod/mixin/CakeBlockMixin.java` | A mixin: how to add code inside Minecraft's own cake block. |
| `java/src/main/java/com/cakemod/PlayerSize.java` | Changing size with the game's built-in `scale` attribute. |
| `java/src/main/java/com/cakemod/ResizePayload.java` | A network message from client to server. |
| `java/src/main/java/com/cakemod/mixin/PlayerMixin.java` | Giving a cake player a cake-shaped hitbox. |
| `java/src/client/java/com/cakemod/client/CakeModClient.java` | The R and L keys. |
| `java/src/client/java/com/cakemod/client/CakeRendering.java` | How Minecraft draws entities, in two steps. Also the cake's animation. |
| `java/src/client/java/com/cakemod/client/mixin/AvatarRendererMixin.java` | Drawing step 1: notice that a player is a cake. |
| `java/src/client/java/com/cakemod/client/mixin/LivingEntityRendererMixin.java` | Drawing step 2: draw a cake instead of a person. |
| `java/src/client/java/com/cakemod/client/mixin/JigglyPlayerMixin.java` | The jelly wobble: animation with a spring. |
| `java/src/client/java/com/cakemod/client/mixin/CameraMixin.java` | Stopping tiny players from seeing through walls. |
| `java/src/main/resources/assets/cakemod/lang/en_us.json` | All the text the mod shows, in one place. |
| `java/src/gametest/java/com/cakemod/test/CakeModPlayTest.java` | A robot that plays the real game to test the mod. |

### What happens when you eat cake

1. You right-click a cake. Minecraft runs its own method `CakeBlock.eat`.
2. `CakeBlockMixin` has added a line to the end of that method, which calls `CakeState.onAteSlice`.
3. `onAteSlice` adds 1 to your slice count (7 slices make one whole cake). The count is a **data attachment**, so Fabric saves it with the world and sends it to every client.
4. On each client, `AvatarRendererMixin` sees the count says "cake" and `LivingEntityRendererMixin` draws a cake block where your body would be.

### What happens when you hold R

1. `CakeModClient` checks 20 times a second whether R is held.
2. If it is, the client sends a `ResizePayload` to the server: "this player wants to grow".
3. The server runs `PlayerSize.resize`, which raises your `scale` attribute by 3%.
4. Before that counts, `PlayerSize` checks that your bigger body fits. If it doesn't, you are moved aside or stay the size you were.
5. Minecraft does the rest: it already knows how to save that attribute, send it to clients, and resize your body, hitbox and camera.

The client only ever *asks*. The server decides. That habit matters once you play with other people, because a player's own client can be modified to lie.

### Words you will meet

- **Fabric Loader**: the program that loads mods into Minecraft.
- **Fabric API**: a library of helpers for mods (events, networking, key bindings, saved data).
- **Entrypoint**: a class Fabric calls when the game starts. Ours are `CakeMod` and `CakeModClient`.
- **Mixin**: code that gets merged into one of Minecraft's classes when the game starts. Use one when Fabric API has no ready-made event for what you need.
- **Event**: a "call me when this happens" hook, like "every tick" or "a player respawned".
- **Tick**: one step of the game. There are 20 per second.
- **Identifier**: a name like `minecraft:cake` or `cakemod:resize`. The part before the colon says who owns it.
- **Attribute**: a named number on a living thing, like max health or scale.
- **Payload / packet**: a message sent between client and server.
- **Gradle**: the build tool. `build.gradle` and `gradle.properties` are its settings; the version numbers live in `gradle.properties`.

## Things to try

Small changes first. Change something, run `./mc runClient`, and see what happens.

1. Make it take 3 cakes instead of 9: change `CAKES_TO_TRANSFORM` in `CakeState.java`.
2. Grow faster: change `STEP` in `PlayerSize.java`.
3. Change the messages in `en_us.json`.
4. Turn into something else: in `AvatarRendererMixin.java`, swap `Blocks.CAKE` for `Blocks.TNT` or `Blocks.PUMPKIN`.
5. Play a different sound when you transform: look at `SoundEvents` in `CakeState.java`.
6. Harder: only count a cake when *you* eat its last slice. In `CakeBlockMixin`, the `state` argument knows how many bites the cake had (`state.getValue(CakeBlock.BITES)`), and the last slice is the one eaten when that number is 6.
7. Harder: add a third key that resets your size to normal. You will need a new key mapping and either a new payload or an extra value in `ResizePayload`.

## Finding your own way around Minecraft's code

Nobody memorises Minecraft's code. The way this mod was written is the way you will write yours:

1. Run `./mc genSources` once. Now your editor can open Minecraft's classes.
2. Find the vanilla thing closest to what you want. Want to draw a block on an entity? Look at how the enderman carries one (`EndermanRenderer`, `CarriedBlockLayer`).
3. Copy the idea, not the whole file.

Good places to learn more:

- Fabric documentation, including a section on mixins: <https://docs.fabricmc.net/develop/>
- The template this project started from: <https://github.com/FabricMC/fabric-example-mod>
- Fabric versions for `gradle.properties`: <https://fabricmc.net/develop/>

An editor that understands Java makes all of this much easier. IntelliJ IDEA Community Edition is free and is what most modders use: open this folder in it and it will read the Gradle files by itself.

## Moving to a newer Minecraft

Minecraft's code changes between versions, so a mod is built for one version. To update, change the version numbers in `gradle.properties` (and `"minecraft"` in `fabric.mod.json`), run `./mc build`, and fix what no longer compiles. The mixins are the likeliest part to break, because they name vanilla methods directly.
