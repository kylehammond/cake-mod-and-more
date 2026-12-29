package com.cakemod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;

/**
 * Small shared bits used by the two rendering mixins.
 *
 * <p><b>How Minecraft draws an entity</b> (this is the part that surprises people):
 * it happens in two separate steps.
 * <ol>
 *   <li><b>Extract</b>: copy everything needed to draw the entity (position, pose, skin...)
 *       out of the live entity into a plain "render state" object.</li>
 *   <li><b>Submit</b>: draw using <i>only</i> that render state. The entity itself is not
 *       available any more at this point.</li>
 * </ol>
 * So to draw a player as a cake we need to (1) remember "this one is a cake" during
 * extract, and (2) read it back during submit. Vanilla render states have no "is a cake"
 * field, but Fabric API lets us stash extra data on any render state under a key.
 */
public final class CakeRendering {
	/**
	 * The key for our extra data. What we store is a ready-to-draw cake block model.
	 * If a player's render state has no cake model (or an empty one), they are not a cake.
	 */
	public static final RenderStateDataKey<BlockModelRenderState> CAKE_MODEL = RenderStateDataKey.create(() -> "cakemod:cake_model");

	/** How stretched the cake is right now: see {@link Jiggly}. */
	public static final RenderStateDataKey<Float> STRETCH = RenderStateDataKey.create(() -> "cakemod:stretch");

	/** Tells the block-model code who is asking. Vanilla makes one of these per use, so we do too. */
	public static final BlockDisplayContext DISPLAY_CONTEXT = BlockDisplayContext.create();

	private CakeRendering() {
	}

	/**
	 * Brings the cake to life by moving, tilting and stretching it a little, differently every frame.
	 * There is no list of poses: each number is worked out from what the player is doing.
	 */
	public static void animate(PoseStack poseStack, AvatarRenderState state) {
		float walking = Math.min(state.walkAnimationSpeed, 1.0F); // 0 standing still, 1 running
		// sin() goes smoothly up and down between -1 and 1: just right for anything that repeats.
		float swing = Mth.sin(state.walkAnimationPos * 0.6662F); // the speed Minecraft swings legs at
		float hop = Math.abs(swing) * walking;
		float breath = Mth.sin(state.ageInTicks * 0.12F) * 0.04F * (1.0F - walking);

		float tall = 1.0F + state.getDataOrDefault(STRETCH, 0.0F) + hop * 0.3F - walking * 0.15F + breath;
		// A dying cake goes splat.
		tall *= Math.max(1.0F - state.deathTime / 8.0F, 0.1F);
		// Squashed things get wider and stretched things thinner. Not much wider, or it would poke into walls.
		float wide = Math.min(1.0F / Mth.sqrt(tall), 1.08F);

		poseStack.translate(0.0F, hop * 0.3F, 0.0F);
		// Waddle from side to side, seen from the way you face.
		poseStack.rotateDegrees(Axis.YP, -state.bodyRot);
		poseStack.rotateDegrees(Axis.ZP, swing * walking * 12.0F);
		poseStack.rotateDegrees(Axis.YP, state.bodyRot);
		poseStack.scale(wide, tall, wide);
	}
}
