package com.cakemod.client;

import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;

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

	/** Tells the block-model code who is asking. Vanilla makes one of these per use, so we do too. */
	public static final BlockDisplayContext DISPLAY_CONTEXT = BlockDisplayContext.create();

	private CakeRendering() {
	}
}
