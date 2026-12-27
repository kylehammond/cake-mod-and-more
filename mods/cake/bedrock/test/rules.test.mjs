import test from "node:test";
import assert from "node:assert";
import { isCake, resize, SIZES } from "../behavior_pack/scripts/rules.js";

test("the 9th whole cake turns you into a cake, the 10th turns you back", () => {
	assert.equal(isCake(62), false);
	assert.equal(isCake(63), true);
	assert.equal(isCake(70), false);
	assert.equal(isCake(77), true);
});

test("size stops at both ends", () => {
	assert.equal(resize(0, false), 0);
	assert.equal(resize(SIZES.length - 1, true), SIZES.length - 1);
});
