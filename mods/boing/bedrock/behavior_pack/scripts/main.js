import { world } from "@minecraft/server";

// How hard you bounce. Try 2, and bring a bucket of water.
const POWER = 0.7;

// "When a player uses an item, do this."
world.afterEvents.itemUse.subscribe((event) => {
	const player = event.source;
	const holdingStick = event.itemStack.typeId === "minecraft:stick";

	if (holdingStick && player.isOnGround) {
		player.applyKnockback({ x: 0, z: 0 }, POWER); // sideways, then up
	}
});
