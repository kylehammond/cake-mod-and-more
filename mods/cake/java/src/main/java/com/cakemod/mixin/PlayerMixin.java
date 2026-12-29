package com.cakemod.mixin;

import com.cakemod.CakeState;
import com.cakemod.PlayerSize;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Gives a cake player a cake-shaped <b>hitbox</b>: the invisible box that bumps into blocks.
 * With a person's hitbox (thin and tall) the sides of the cake would poke into walls.
 *
 * <p>This mixin "extends" the same parent as Player, so it can override methods the way a
 * normal subclass would. It runs on the client and the server, so both agree on your shape.
 */
@Mixin(Player.class)
public abstract class PlayerMixin extends Avatar {
	@Unique
	private boolean cakemod$wasCake;

	/** Never called. Java insists on a constructor because the parent class has one. */
	protected PlayerMixin(EntityType<? extends LivingEntity> type, Level level) {
		super(type, level);
	}

	/** Minecraft asks this for the body's width and height, and then multiplies by your size. */
	@Override
	public EntityDimensions getDefaultDimensions(Pose pose) {
		return CakeState.isCake(this) ? PlayerSize.CAKE_BODY : super.getDefaultDimensions(pose);
	}

	/** Runs whenever the body may have changed. If it grew into a block, move out of it. */
	@Override
	public void refreshDimensions() {
		EntityDimensions oldBody = EntityDimensions.scalable(this.getBbWidth(), this.getBbHeight());
		super.refreshDimensions();
		boolean grew = this.getBbWidth() > oldBody.width() || this.getBbHeight() > oldBody.height();
		// Other people's positions come from the server, so each game only moves its own player.
		boolean ours = !this.level().isClientSide() || ((Player) (Object) this).isLocalPlayer();
		if (grew && ours && !this.firstTick && !this.isPassenger() && !this.isSleeping() && !PlayerSize.fits(this)) {
			this.fudgePositionAfterSizeChange(oldBody);
		}
	}

	/** Notices the moment you turn into a cake or back, and changes the body to match. */
	@Inject(method = "tick", at = @At("HEAD"))
	private void cakemod$changeShape(CallbackInfo ci) {
		boolean isCake = CakeState.isCake(this);
		if (isCake != this.cakemod$wasCake) {
			this.cakemod$wasCake = isCake;
			PlayerSize.onShapeChanged((Player) (Object) this);
		}
	}
}
