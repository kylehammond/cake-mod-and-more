package com.boing;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Items;

public class Boing implements ModInitializer {
	// How hard you bounce. Try 2, and bring a bucket of water.
	static final double POWER = 0.7;

	// Minecraft runs this once, when the game starts.
	@Override
	public void onInitialize() {
		// "When a player uses an item, do this."
		UseItemCallback.EVENT.register((player, world, hand) -> {
			boolean holdingStick = player.getItemInHand(hand).is(Items.STICK);

			if (holdingStick && player.onGround()) {
				player.push(0, POWER, 0); // sideways, up, sideways
				return InteractionResult.SUCCESS; // we did something
			}
			return InteractionResult.PASS; // not for us: let Minecraft carry on as usual
		});
	}
}
