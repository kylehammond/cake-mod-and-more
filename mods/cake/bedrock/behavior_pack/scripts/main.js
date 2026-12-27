// START HERE (Bedrock). The game runs this file when the world opens.
import { world, system, ItemStack } from "@minecraft/server";
import { SLICES_PER_CAKE, TICKS_PER_BITE, SIZES, NORMAL_SIZE, cakesEaten, isCake, resize } from "./rules.js";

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

	const before = player.getDynamicProperty(SLICES) ?? 0;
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

// Growing and shrinking: hold a mushroom and use it.
world.afterEvents.itemUse.subscribe(({ source, itemStack }) => {
	if (!ITEMS.includes(itemStack.typeId)) return;
	const index = resize(source.getDynamicProperty(SIZE) ?? NORMAL_SIZE, itemStack.typeId === ITEMS[0]);
	source.setDynamicProperty(SIZE, index);
	source.triggerEvent(`cakemod:size_${index}`);
	source.onScreenDisplay.setActionBar(`Size: ${SIZES[index]}x`);
});

// Joining or coming back to life: put your shape and size back, and hand out any missing mushroom.
world.afterEvents.playerSpawn.subscribe(({ player }) => {
	player.setProperty(LOOKS_LIKE_CAKE, isCake(player.getDynamicProperty(SLICES) ?? 0));
	player.triggerEvent(`cakemod:size_${player.getDynamicProperty(SIZE) ?? NORMAL_SIZE}`);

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
