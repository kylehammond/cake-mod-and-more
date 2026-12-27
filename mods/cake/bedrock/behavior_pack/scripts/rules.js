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

export function resize(index, grow) {
	return Math.min(Math.max(index + (grow ? 1 : -1), 0), SIZES.length - 1);
}
