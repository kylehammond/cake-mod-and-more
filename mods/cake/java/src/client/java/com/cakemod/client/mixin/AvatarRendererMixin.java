package com.cakemod.client.mixin;

import com.cakemod.CakeState;
import com.cakemod.client.CakeRendering;
import com.cakemod.client.Jiggly;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Step 1 of drawing a cake player: the <b>extract</b> step (see {@link CakeRendering}).
 *
 * <p>{@code AvatarRenderer} is the vanilla class that draws players. We add code to it
 * that checks "is this player a cake?" and, if so, puts a cake block model into the
 * render state for {@link LivingEntityRendererMixin} to draw.
 */
@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin {
	/**
	 * {@code @Unique} adds a brand new field to the vanilla class. The "cakemod$" prefix
	 * keeps the name from clashing with another mod doing the same trick.
	 * The resolver is the tool that looks up the 3D model for a block.
	 */
	@Unique
	private BlockModelResolver cakemod$blockModelResolver;

	/** {@code <init>} is the constructor. We grab the resolver from the context it is given. */
	@Inject(method = "<init>", at = @At("TAIL"))
	private void cakemod$keepResolver(EntityRendererProvider.Context context, boolean slimSteve, CallbackInfo ci) {
		this.cakemod$blockModelResolver = context.getBlockModelResolver();
	}

	/**
	 * Runs at the end ("TAIL") of the vanilla extract step, every frame, for every visible player.
	 *
	 * <p>The long text after the method name is a "descriptor": the exact argument and return
	 * types in the JVM's own notation. It is only needed here because the class has more than
	 * one method called extractRenderState and we must say which one we mean.
	 */
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
	private void cakemod$extractCake(Avatar entity, AvatarRenderState state, float partialTicks, CallbackInfo ci) {
		BlockModelRenderState cakeModel = state.getData(CakeRendering.CAKE_MODEL);

		// CakeState.isCake works here because the cake count is synced to every client.
		if (CakeState.isCake(entity)) {
			if (cakeModel == null) {
				cakeModel = new BlockModelRenderState();
				state.setData(CakeRendering.CAKE_MODEL, cakeModel);
			}
			// Blocks.CAKE.defaultBlockState() is a whole, uneaten cake.
			this.cakemod$blockModelResolver.update(cakeModel, Blocks.CAKE.defaultBlockState(), CakeRendering.DISPLAY_CONTEXT);
			state.setData(CakeRendering.STRETCH, entity instanceof Jiggly jiggly ? jiggly.cakemod$getStretch(partialTicks) : 0.0F);
		} else if (cakeModel != null) {
			// Render states are reused between frames, so wipe any cake left from before.
			cakeModel.clear();
		}
	}

	/**
	 * In first person the game draws your arm with this method. A cake has no arms, so when
	 * YOU are a cake we cancel it. {@code cancellable = true} plus {@code ci.cancel()} means
	 * "stop here and skip the rest of the vanilla method".
	 */
	@Inject(method = "submitHand", at = @At("HEAD"), cancellable = true)
	private void cakemod$hideCakeArms(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords,
			Identifier skinTexture, ModelPart arm, boolean hasSleeve, CallbackInfo ci) {
		var player = Minecraft.getInstance().player;
		if (player != null && CakeState.isCake(player)) {
			ci.cancel();
		}
	}
}
