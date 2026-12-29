package com.cakemod.client.mixin;

import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Stops tiny players from seeing through walls.
 *
 * <p>The camera does not draw anything closer than 0.05 blocks (the "near plane"). A tiny
 * player's eyes get closer to a wall than that, so the wall vanished and it looked as if you
 * were inside the block. Here those distances shrink along with you.
 */
@Mixin(Camera.class)
public abstract class CameraMixin {
	/** {@code @Shadow} means: this field is already in Minecraft's class, let me use it. */
	@Shadow
	private Entity entity;

	/** {@code @ModifyConstant} swaps a number that is written inside Minecraft's own method. */
	@ModifyConstant(method = {"update", "createCullFrustum"}, constant = @Constant(floatValue = 0.05F))
	private float cakemod$nearPlane(float distance) {
		return distance * this.cakemod$smallness();
	}

	/** The same for how far the outside view keeps the camera away from blocks. */
	@ModifyConstant(method = "getMaxZoom", constant = @Constant(floatValue = 0.1F))
	private float cakemod$cameraGap(float distance) {
		return distance * this.cakemod$smallness();
	}

	/** 1 for normal and big players, less for small ones. */
	@Unique
	private float cakemod$smallness() {
		return this.entity instanceof LivingEntity living ? Math.min(living.getScale(), 1.0F) : 1.0F;
	}
}
