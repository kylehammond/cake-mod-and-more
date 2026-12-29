// A tiny pretend Minecraft, so the real main.js can run in the tests: full blocks, one player, no gravity.
// It only behaves the way Mojang's documentation says. It can't replace trying the add-on in the game.
import { BODIES, SIZES } from "../behavior_pack/scripts/rules.js";

const listeners = {};
const jobs = []; // { at, every, run }
const event = (name) => ({ subscribe: (listener) => (listeners[name] = listener) });

export const blocks = new Set(); // solid blocks, as "x,y,z"
const key = (x, y, z) => [x, y, z].map(Math.floor).join();

export const world = {
	beforeEvents: { playerInteractWithBlock: event("interact") },
	afterEvents: { itemUse: event("itemUse"), playerSpawn: event("spawn") },
	getAllPlayers: () => [player],
};
export const system = {
	currentTick: 0,
	run: (run) => jobs.push({ at: system.currentTick + 1, run }),
	runTimeout: (run, ticks) => jobs.push({ at: system.currentTick + ticks, run }),
	runInterval: (run, ticks) => jobs.push({ at: ticks, every: ticks, run }),
};
export class ItemStack {
	constructor(typeId) {
		this.typeId = typeId;
	}
}

const dimension = {
	playSound() {},
	getBlock: (location) => cake.at === key(location.x, location.y, location.z) ? cakeBlock(location) : undefined,
	// Walks along the ray in small steps until it is inside a solid block.
	getBlockFromRay(from, way, { maxDistance }) {
		for (let d = 0; d <= maxDistance; d += 0.01) {
			const [x, y, z] = [from.x + way.x * d, from.y + way.y * d, from.z + way.z * d];
			if (!blocks.has(key(x, y, z))) continue;
			const location = { x: Math.floor(x), y: Math.floor(y), z: Math.floor(z) };
			return { block: { location }, faceLocation: { x: x - location.x, y: y - location.y, z: z - location.z } };
		}
	},
};

export const cake = { at: undefined, bites: 0 };
function cakeBlock(location) {
	return {
		typeId: "minecraft:cake", location, dimension,
		permutation: { getState: () => cake.bites, withState: (_, bites) => bites },
		setPermutation: (bites) => (cake.bites = bites),
		setType: () => (cake.at = undefined),
	};
}

const saved = {};
export const player = {
	id: "1", isValid: true, isSneaking: false, dimension, saved,
	location: { x: 0.5, y: 0, z: 0.5 },
	size: 1, body: BODIES.person, looksLikeCake: false, message: "",
	getDynamicProperty: (name) => saved[name],
	setDynamicProperty: (name, value) => (saved[name] = value),
	setProperty: (_, value) => (player.looksLikeCake = value),
	triggerEvent(name) {
		if (name.startsWith("cakemod:size_")) player.size = SIZES[Number(name.split("_").pop())];
		else player.body = BODIES[name.replace("cakemod:", "")];
	},
	teleport: (location) => (player.location = { ...location }),
	getComponent: () => undefined,
	getAABB: () => ({ center: { ...player.location, y: player.location.y + (player.body.height / 2) * player.size } }),
	onScreenDisplay: { setActionBar: (text) => (player.message = text), setTitle: (text) => (player.message = text) },
};

// --- what the tests do to the world ---

export function wait(ticks) {
	for (let i = 0; i < ticks; i++) {
		system.currentTick++;
		for (const job of jobs.splice(0)) {
			if (job.at > system.currentTick) jobs.push(job);
			else {
				job.run();
				if (job.every) jobs.push({ ...job, at: system.currentTick + job.every });
			}
		}
	}
}
export const useItem = (typeId) => listeners.itemUse({ source: player, itemStack: { typeId } });
export const spawn = (initialSpawn) => listeners.spawn({ player, initialSpawn });
export function bite(isFirstEvent = true) {
	const [x, y, z] = cake.at.split(",").map(Number);
	const press = { block: cakeBlock({ x, y, z }), player, isFirstEvent };
	listeners.interact(press);
	return press;
}
export function insideABlock() {
	const { x, y, z } = player.location;
	const half = (player.body.width / 2) * player.size - 0.03;
	for (let px = Math.floor(x - half); px <= Math.floor(x + half); px++)
		for (let py = Math.floor(y + 0.05); py <= Math.floor(y + player.body.height * player.size - 0.03); py++)
			for (let pz = Math.floor(z - half); pz <= Math.floor(z + half); pz++)
				if (blocks.has(key(px, py, pz))) return true;
	return false;
}
