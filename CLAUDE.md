# Cake Mod and More

One repo for a collection of Minecraft mod ideas: `mods/<name>/java` (Fabric) and `mods/<name>/bedrock` (add-on).

- **Every idea ships for both Java and Bedrock**, always.
- The two editions share the *idea*, not the implementation. Design each for how its game and controls work. An
  existing version is not the spec and may not be built well: question it rather than porting it line by line.
- Bedrock is played on a Switch 2, joining a world hosted on a Windows PC. Think controller: no custom keys.
- Readable code with comments: these are for learning from.
- This repo is public: no names, email addresses or family details in files, commits or issues.
- Each mod has a card per edition on the board. A card stays In Progress until tried in the real game.

## Checks
- Java: `cd mods/<name>/java && ./mc build && ./mc runClientGameTest` (opens the game and plays it, about 2 minutes)
  Boing has no tests, on purpose: keep it as bare as a mod can be.
- Bedrock: `cd mods/<name>/bedrock && node --test test/*.mjs && python3 build.py` (makes `dist/*.mcaddon`)
