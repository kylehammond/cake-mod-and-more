// Runs the real main.js in a pretend Minecraft (fake-minecraft.mjs).
import test from "node:test";
import assert from "node:assert";
import { registerHooks } from "node:module";

const fake = new URL("./fake-minecraft.mjs", import.meta.url).href;
registerHooks({
	resolve: (name, context, next) => (name === "@minecraft/server" ? { url: fake, shortCircuit: true } : next(name, context)),
});
const { player, blocks, cake, wait, useItem, spawn, bite, insideABlock } = await import("./fake-minecraft.mjs");
await import("../behavior_pack/scripts/main.js");

const GROW = "cakemod:grow_mushroom";
const SHRINK = "cakemod:shrink_mushroom";
const PERSON = 0, CAKE = 63; // slices eaten

function start(slices) {
	blocks.clear();
	player.location = { x: 0.5, y: 0, z: 0.5 };
	player.saved["cakemod:slices"] = slices;
	player.saved["cakemod:size"] = undefined;
	spawn(true);
	wait(20);
}
function fill(x1, y1, z1, x2, y2, z2) {
	for (let x = x1; x <= x2; x++) for (let y = y1; y <= y2; y++) for (let z = z1; z <= z2; z++) blocks.add([x, y, z].join());
}
function use(item, times) {
	for (let i = 0; i < times; i++) {
		useItem(item);
		wait(8);
		assert.equal(insideABlock(), false, `inside a block at size ${player.size}`);
	}
}

test("a person can grow, and shrink back to normal, but no smaller", () => {
	start(PERSON);
	use(SHRINK, 1);
	assert.equal(player.size, 1);
	assert.match(player.message, /Only cakes/);
	use(GROW, 2);
	assert.equal(player.size, 2);
	use(SHRINK, 5);
	assert.equal(player.size, 1);
});

test("a cake can be small", () => {
	start(CAKE);
	use(SHRINK, 5);
	assert.equal(player.size, 0.25);
});

test("growing beside a wall moves you away from it", () => {
	start(CAKE);
	use(SHRINK, 5);
	fill(-8, 0, 1, 8, 20, 1); // the wall's face is at z = 1
	player.location.z = 1 - 0.4375 * 0.25;
	use(GROW, 8);
	assert.equal(player.size, 6);
	assert.ok(player.location.z < 1 - 0.4375 * 6 + 0.03);
});

test("growing in a small hole stops when it is full", () => {
	start(CAKE);
	use(SHRINK, 5);
	fill(-1, 0, -1, 1, 1, 1);
	blocks.delete("0,0,0");
	use(GROW, 8);
	assert.equal(player.size, 1); // a cake is 0.875 wide, so 1.5x is too wide for the hole
	assert.match(player.message, /No room/);
});

test("walking into a wall while growing puts you right again", () => {
	start(CAKE);
	fill(-8, 0, 3, 8, 20, 3);
	player.location.z = 2.3;
	useItem(GROW);
	player.location.z = 2.55; // your own game was a step ahead
	wait(8);
	assert.equal(insideABlock(), false);
});

// Eats the last slices up to this many, from a cake out of the way.
function eatUpTo(slices) {
	player.saved["cakemod:slices"] = slices - 1;
	cake.at = "0,0,-9";
	cake.bites = 0;
	bite();
	wait(8);
}

test("you keep your size when you turn back, and can then only grow", () => {
	start(CAKE);
	use(SHRINK, 2);
	assert.equal(player.size, 0.5);
	eatUpTo(70);
	wait(100);
	assert.equal(player.looksLikeCake, false);
	assert.equal(player.size, 0.5);
	use(SHRINK, 1);
	assert.equal(player.size, 0.5);
	use(GROW, 1);
	assert.equal(player.size, 0.75);
});

test("turning back under a low roof makes you just small enough", () => {
	start(CAKE);
	fill(-1, 1, -1, 1, 1, 1);
	eatUpTo(70);
	assert.equal(player.size, 0.5);
	assert.equal(insideABlock(), false);
});

test("turning into a cake beside a wall moves you off it", () => {
	start(62);
	fill(-8, 0, 1, 8, 5, 1);
	player.location.z = 0.7;
	eatUpTo(63);
	assert.equal(player.looksLikeCake, true);
	assert.equal(player.size, 1);
	assert.equal(insideABlock(), false);
});

test("a giant who comes back to life in a small place is normal size again", () => {
	start(PERSON);
	use(GROW, 3);
	fill(-3, 0, -3, 3, 5, 3);
	blocks.delete("0,0,0");
	blocks.delete("0,1,0");
	player.location = { x: 0.5, y: 0, z: 0.5 };
	spawn(false);
	wait(10);
	assert.equal(player.size, 1);
	assert.equal(insideABlock(), false);
});

test("eating one whole cake counts 7 slices, and the 9th makes you a cake", () => {
	start(56);
	cake.at = "0,0,1";
	cake.bites = 0;
	for (let i = 0; i < 7; i++) {
		assert.equal(player.looksLikeCake, false);
		assert.equal(bite().cancel, true);
		wait(5);
	}
	assert.equal(cake.at, undefined); // all gone
	assert.equal(player.looksLikeCake, true);
});
