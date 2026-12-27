package com.cakemod.mixin;

import com.cakemod.CakeState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A <b>mixin</b>: a way to add our own code inside one of Minecraft's classes.
 *
 * <p>Fabric API has ready-made events for lots of things, but not for "a player ate cake".
 * So we go to the source. {@code @Mixin(CakeBlock.class)} says "the code below gets merged
 * into Minecraft's CakeBlock class when the game starts". Nothing on disk is changed.
 *
 * <p>The method we care about is {@code CakeBlock.eat(...)}, which runs every time a player
 * right-clicks a cake. To read it yourself, run {@code ./mc genSources} and open CakeBlock
 * in your editor. Reading the game's own code is how you find where to hook in.
 *
 * <p>Mixins must be listed in {@code cakemod.mixins.json} or they are ignored.
 */
@Mixin(CakeBlock.class)
public abstract class CakeBlockMixin {
	/**
	 * {@code @Inject} adds a call to this method inside {@code eat}. {@code @At("RETURN")}
	 * means "just before eat() returns". Our method receives the same arguments as eat()
	 * plus a CallbackInfoReturnable, which lets us look at what eat() is about to return.
	 *
	 * <p>It is static because the method we are injecting into is static.
	 */
	@Inject(method = "eat", at = @At("RETURN"))
	private static void cakemod$countSlice(LevelAccessor level, BlockPos pos, BlockState state, Player player,
			CallbackInfoReturnable<InteractionResult> cir) {
		// eat() runs on the client AND the server. Only the server keeps score, and only a
		// server-side player is a ServerPlayer, so this check picks the server's copy.
		// consumesAction() is true when a slice really was eaten.
		if (cir.getReturnValue().consumesAction() && player instanceof ServerPlayer serverPlayer) {
			CakeState.onAteSlice(serverPlayer);
		}
	}

	/**
	 * Normally you cannot eat cake when your hunger bar is full: eat() begins with
	 * {@code player.canEat(false)}, where false means "not allowed when full". That would
	 * make it very hard to eat 9 whole cakes (63 slices), so {@code @ModifyArg} swaps that
	 * argument for true: cake is always edible.
	 */
	@ModifyArg(method = "eat", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;canEat(Z)Z"))
	private static boolean cakemod$alwaysAllowCake(boolean canAlwaysEat) {
		return true;
	}
}
