package com.cakemod.client.mixin;

import com.cakemod.client.CakeRendering;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Step 2 of drawing a cake player: the <b>submit</b> step (see {@link CakeRendering}).
 *
 * <p>The method that draws a player's body lives in {@code LivingEntityRenderer}, the
 * parent class shared by every living thing (players, cows, zombies...). So this code runs
 * for all of them, and the first thing it does is leave everything except cake players alone.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
	@Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
			at = @At("HEAD"), cancellable = true)
	private void cakemod$drawCakeInstead(LivingEntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector,
			CameraRenderState camera, CallbackInfo ci) {
		// Not a player? Invisible or spectating? Then let vanilla draw as usual.
		if (!(state instanceof AvatarRenderState avatar) || avatar.isInvisible || avatar.isSpectator) {
			return;
		}
		BlockModelRenderState cakeModel = avatar.getData(CakeRendering.CAKE_MODEL);
		if (cakeModel == null || cakeModel.isEmpty()) {
			return;
		}

		// A PoseStack is the "where, how big, and which way round" for whatever is drawn next.
		// push/pop work like save/undo: changes made in between only affect our cake.
		// When we get here the stack already sits at the player's feet.
		poseStack.pushPose();
		// Your size from the R and L keys. Scale 1 draws the cake at the size of a placed cake.
		poseStack.scale(avatar.scale, avatar.scale, avatar.scale);
		// We don't turn the cake when you turn: hitboxes never turn, so its corners would poke into walls.
		// A cake looks the same from every side anyway.
		CakeRendering.animate(poseStack, avatar);
		// A block model's corner is at 0,0,0. Slide it half a block so its middle is on the player.
		poseStack.translate(-0.5F, 0.0F, -0.5F);
		// The overlay makes the cake flash red when the player is hurt, like a normal player does.
		int overlay = LivingEntityRenderer.getOverlayCoords(avatar, 0.0F);
		cakeModel.submit(poseStack, submitNodeCollector, avatar.lightCoords, overlay, avatar.outlineColor);
		poseStack.popPose();

		// Skip the vanilla method, so the normal player body, armor and name tag are not drawn.
		ci.cancel();
	}
}
