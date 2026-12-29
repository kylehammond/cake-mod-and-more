import test from "node:test";
import assert from "node:assert";
import { isCake, resize, NORMAL_SIZE, SIZES } from "../behavior_pack/scripts/rules.js";

test("the 9th whole cake turns you into a cake, the 10th turns you back", () => {
	assert.equal(isCake(62), false);
	assert.equal(isCake(63), true);
	assert.equal(isCake(70), false);
	assert.equal(isCake(77), true);
});

test("size stops at both ends, and a person stops at normal", () => {
	assert.equal(resize(0, false, true), 0);
	assert.equal(resize(SIZES.length - 1, true, true), SIZES.length - 1);
	assert.equal(resize(NORMAL_SIZE, false, false), NORMAL_SIZE);
	assert.equal(resize(NORMAL_SIZE + 1, false, false), NORMAL_SIZE);
	assert.equal(resize(NORMAL_SIZE, false, true), NORMAL_SIZE - 1);
});
