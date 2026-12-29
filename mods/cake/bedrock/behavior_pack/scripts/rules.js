// The Bedrock rules, with no Minecraft in them so they can be tested on any computer.

export const CAKES_TO_TRANSFORM = 9;
export const SLICES_PER_CAKE = 7;
// Ticks between bites while the button is held (20 ticks = 1 second), so 63 slices isn't 63 presses.
export const TICKS_PER_BITE = 5;

// Bedrock can only be sizes that are listed ahead of time. build.py reads this list.
export const SIZES = [0.25, 0.5, 0.75, 1, 1.5, 2, 3, 4, 6];
export const NORMAL_SIZE = SIZES.indexOf(1);

export function cakesEaten(slices) {
	return Math.floor(slices / SLICES_PER_CAKE);
}

// The 9th cake makes you a cake, the 10th turns you back, and so on.
export function isCake(slices) {
	const eaten = cakesEaten(slices);
	return eaten >= CAKES_TO_TRANSFORM && (eaten - CAKES_TO_TRANSFORM) % 2 === 0;
}

// One step bigger or smaller. Being smaller than normal is only for cakes.
export function resize(index, grow, cake) {
	if (grow) return Math.min(index + 1, SIZES.length - 1);
	const smallest = cake ? 0 : NORMAL_SIZE;
	return index > smallest ? index - 1 : index;
}

// A normal player is this wide and tall, in blocks.
const WIDTH = 0.6;
const HEIGHT = 1.8;

// Points all over the outside of a body, less than a thin wall apart. `feet` is where the player stands.
// The body is measured a tiny bit small, so touching a wall or standing on a carpet is fine.
export function bodyPoints(feet, size) {
	const half = (WIDTH * size) / 2 - 0.02;
	const xs = spread(feet.x - half, feet.x + half);
	const ys = spread(feet.y + 0.1, feet.y + HEIGHT * size - 0.02);
	const zs = spread(feet.z - half, feet.z + half);
	const outside = (list, i) => i === 0 || i === list.length - 1;
	const points = [];
	xs.forEach((x, i) => ys.forEach((y, j) => zs.forEach((z, k) => {
		if (outside(xs, i) || outside(ys, j) || outside(zs, k)) points.push({ x, y, z });
	})));
	return points;
}

// Numbers from low to high, evenly spaced and never more than 0.4 apart.
function spread(low, high) {
	const steps = Math.ceil((high - low) / 0.4);
	return Array.from({ length: steps + 1 }, (_, i) => low + ((high - low) * i) / steps);
}

// Where you could stand after growing: right here first, then a small shuffle to each side, nearest first.
export function spotsNearby(feet, oldSize, newSize) {
	const reach = (WIDTH * (newSize - oldSize)) / 2;
	const shuffles = [0, -reach / 2, reach / 2, -reach, reach];
	return shuffles
		.flatMap((x) => shuffles.map((z) => ({ x, z })))
		.sort((a, b) => Math.hypot(a.x, a.z) - Math.hypot(b.x, b.z))
		.map(({ x, z }) => ({ x: feet.x + x, y: feet.y, z: feet.z + z }));
}
