package com.cakemod.client.mixin;

import com.cakemod.client.Jiggly;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The wobble. It works like a weight on a <b>spring</b>, which is how a lot of game animation is done:
 * the spring pulls the stretch towards a target, and overshoots a little each time.
 *
 * <p>Moving fast up or down makes the target taller. When you land the target drops back to
 * zero, the spring overshoots, and that is the squash. Nobody has to write "now squash".
 */
@Mixin(AbstractClientPlayer.class)
public abstract class JigglyPlayerMixin implements Jiggly {
	@Unique
	private float cakemod$stretch;
	@Unique
	private float cakemod$oldStretch;
	@Unique
	private float cakemod$stretchSpeed;

	@Inject(method = "tick", at = @At("TAIL"))
	private void cakemod$wobble(CallbackInfo ci) {
		AbstractClientPlayer self = (AbstractClientPlayer) (Object) this;
		float fallSpeed = (float) Math.abs(self.getY() - self.yo);
		float target = Math.min(fallSpeed, 0.4F);

		this.cakemod$oldStretch = this.cakemod$stretch;
		this.cakemod$stretchSpeed += (target - this.cakemod$stretch) * 0.45F; // the pull of the spring
		this.cakemod$stretchSpeed *= 0.75F; // friction, so it stops in the end
		this.cakemod$stretch = Math.clamp(this.cakemod$stretch + this.cakemod$stretchSpeed, -0.4F, 0.5F);
	}

	/** Frames are drawn between ticks, so slide smoothly from the last value to this one. */
	@Override
	public float cakemod$getStretch(float partialTicks) {
		return Mth.lerp(partialTicks, this.cakemod$oldStretch, this.cakemod$stretch);
	}
}
