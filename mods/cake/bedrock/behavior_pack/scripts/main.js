// START HERE (Bedrock). The game runs this file when the world opens.
import { world, system, ItemStack } from "@minecraft/server";
import {
	SLICES_PER_CAKE, TICKS_PER_BITE, SIZES, NORMAL_SIZE, cakesEaten, isCake, resize, bodyPoints, spotsNearby,
} from "./rules.js";

const SLICES = "cakemod:slices"; // saved on the player
const SIZE = "cakemod:size"; // saved on the player: a place in the SIZES list
const LOOKS_LIKE_CAKE = "cakemod:is_cake"; // sent to every screen, so it can draw the cake
const ITEMS = ["cakemod:grow_mushroom", "cakemod:shrink_mushroom"];
const lastBite = new Map(); // player id -> the tick they last bit

// Eating cake. We stop the game's own bite and do it ourselves, so cake can be eaten even when you are not hungry.
world.beforeEvents.playerInteractWithBlock.subscribe((event) => {
	const { block, player, itemStack } = event;
	if (block.typeId !== "minecraft:cake") return;
	// Leave candles (to decorate) and sneak-placing to the game.
	if (itemStack && (itemStack.typeId.endsWith("candle") || player.isSneaking)) return;
	event.cancel = true;
	// A new press bites at once; holding the button bites again every few ticks.
	if (!event.isFirstEvent && system.currentTick - (lastBite.get(player.id) ?? 0) < TICKS_PER_BITE) return;
	lastBite.set(player.id, system.currentTick);
	const { dimension, location } = block;
	// The world can't be changed during a "before" event, so do it a moment later.
	system.run(() => eatSlice(player, dimension.getBlock(location)));
});

function eatSlice(player, cake) {
	if (cake?.typeId !== "minecraft:cake") return;
	const bites = cake.permutation.getState("bite_counter");
	if (bites + 1 < SLICES_PER_CAKE) cake.setPermutation(cake.permutation.withState("bite_counter", bites + 1));
	else cake.setType("minecraft:air");

	const hunger = player.getComponent("minecraft:player.hunger");
	if (hunger) hunger.setCurrentValue(Math.min(hunger.currentValue + 2, hunger.effectiveMax));
	player.dimension.playSound("random.eat", player.location);

	const before = slicesEaten(player);
	const slices = before + 1;
	player.setDynamicProperty(SLICES, slices);
	player.setProperty(LOOKS_LIKE_CAKE, isCake(slices));

	if (isCake(slices) !== isCake(before)) {
		player.dimension.playSound("random.levelup", player.location, { pitch: isCake(slices) ? 1.6 : 0.8 });
		player.onScreenDisplay.setTitle(isCake(slices) ? "You are a cake!" : "You are you again!");
	} else {
		player.onScreenDisplay.setActionBar(
			`Cakes eaten: ${cakesEaten(slices)}  (slice ${slices % SLICES_PER_CAKE} of ${SLICES_PER_CAKE})`,
		);
	}
}

const slicesEaten = (player) => player.getDynamicProperty(SLICES) ?? 0;
const sizeOf = (player) => player.getDynamicProperty(SIZE) ?? NORMAL_SIZE;

// Growing and shrinking: hold a mushroom and use it.
world.afterEvents.itemUse.subscribe(({ source, itemStack }) => {
	if (!ITEMS.includes(itemStack.typeId)) return;
	const grow = itemStack.typeId === ITEMS[0];
	const cake = isCake(slicesEaten(source));
	const index = resize(sizeOf(source), grow, cake);
	let message = `Size: ${SIZES[index]}x`;
	if (!grow && !cake && index === sizeOf(source)) message = "Only cakes can be smaller than normal";
	else if (!changeSize(source, index)) message = "No room to grow here";
	source.onScreenDisplay.setActionBar(message);
});

// A small cake who turned back into a person grows to normal, a size at a time, as soon as there is room.
system.runInterval(() => {
	for (const player of world.getAllPlayers()) {
		if (isCake(slicesEaten(player)) || sizeOf(player) >= NORMAL_SIZE) continue;
		if (!changeSize(player, sizeOf(player) + 1)) player.onScreenDisplay.setActionBar("No room to grow here");
	}
}, 10);

// Changes the size, but only if the new body fits. Otherwise you would grow into the block next to you and suffocate.
function changeSize(player, index) {
	const old = sizeOf(player);
	if (index > old && !makeFit(player, index, old)) return false;
	setSize(player, index);
	if (index > old) checkAgainSoon(player, index, old);
	return true;
}

function setSize(player, index) {
	player.setDynamicProperty(SIZE, index);
	player.triggerEvent(`cakemod:size_${index}`);
}

// You may have been walking while you grew, so look again a moment later and go back if it went wrong.
function checkAgainSoon(player, index, old) {
	system.runTimeout(() => {
		if (player.isValid && sizeOf(player) === index && !makeFit(player, index, old)) setSize(player, old);
	}, 5);
}

// Finds a place for a body of this size, here or a small shuffle away. Returns false if there is none.
function makeFit(player, index, old) {
	const spots = spotsNearby(player.location, SIZES[old], SIZES[index]);
	const spot = spots.find((feet) => hasRoom(player, feet, SIZES[index]));
	if (!spot) return false;
	if (spot !== spots[0]) player.teleport(spot, { keepVelocity: true });
	return true;
}

// Looks from the middle of your body to points all over the new one. Anything solid in the way means no room.
function hasRoom(player, feet, size) {
	const middle = player.getAABB().center;
	return bodyPoints(feet, size).every((point) => {
		const [x, y, z] = [point.x - middle.x, point.y - middle.y, point.z - middle.z];
		const distance = Math.hypot(x, y, z);
		const way = { x: x / distance, y: y / distance, z: z / distance };
		const hit = player.dimension.getBlockFromRay(middle, way, { maxDistance: Math.ceil(distance) });
		if (!hit) return true;
		const at = (axis) => hit.block.location[axis] + hit.faceLocation[axis] - middle[axis];
		return Math.hypot(at("x"), at("y"), at("z")) >= distance;
	});
}

// Joining or coming back to life: put your shape and size back, and hand out any missing mushroom.
world.afterEvents.playerSpawn.subscribe(({ player, initialSpawn }) => {
	player.setProperty(LOOKS_LIKE_CAKE, isCake(slicesEaten(player)));
	setSize(player, sizeOf(player));
	// A giant may not fit where they come back to life. If not, they go back to normal size.
	if (!initialSpawn && sizeOf(player) > NORMAL_SIZE) checkAgainSoon(player, sizeOf(player), NORMAL_SIZE);

	const inventory = player.getComponent("minecraft:inventory")?.container;
	if (!inventory) return;
	const have = new Set();
	for (let slot = 0; slot < inventory.size; slot++) have.add(inventory.getItem(slot)?.typeId);
	for (const id of ITEMS.filter((id) => !have.has(id))) {
		const item = new ItemStack(id);
		item.keepOnDeath = true;
		inventory.addItem(item);
	}
});
