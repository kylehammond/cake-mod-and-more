package com.cakemod.client;

import com.cakemod.CakeMod;
import com.cakemod.ResizePayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/**
 * The client entrypoint: listed under {@code "entrypoints" -> "client"} in fabric.mod.json.
 * It only runs in the game you play, never on a dedicated server (which has no keyboard
 * and no screen). Its job here is the R and L keys.
 */
public class CakeModClient implements ClientModInitializer {
	/** Our own heading in Options > Controls > Key Binds. Its label comes from en_us.json. */
	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(CakeMod.id("main"));

	// A KeyMapping is a named action with a default key. Because we register real key
	// mappings (instead of checking for the letter R ourselves), players can rebind them
	// in the Controls screen like any other key.
	private static final KeyMapping GROW_KEY = new KeyMapping("key.cakemod.grow", InputConstants.KEY_R, CATEGORY);
	private static final KeyMapping SHRINK_KEY = new KeyMapping("key.cakemod.shrink", InputConstants.KEY_L, CATEGORY);

	@Override
	public void onInitializeClient() {
		KeyMappingHelper.registerKeyMapping(GROW_KEY);
		KeyMappingHelper.registerKeyMapping(SHRINK_KEY);

		// The game runs in "ticks": 20 times a second it updates everything once.
		// An event is a list of "call me when this happens" methods; here we ask to be
		// called at the end of every client tick.
		ClientTickEvents.END_CLIENT_TICK.register(CakeModClient::onEndTick);

		ClientLifecycleEvents.CLIENT_STARTED.register(CakeModClient::freeTheLKey);
	}

	private static void onEndTick(Minecraft minecraft) {
		// No player means we are on the title screen, so there is nobody to resize.
		// canSend is false if the server we joined does not have this mod installed.
		if (minecraft.player == null || !ClientPlayNetworking.canSend(ResizePayload.TYPE)) {
			return;
		}

		// isDown() stays true for as long as the key is held, so holding R keeps growing.
		// (Keys count as released while a screen such as chat or the inventory is open.)
		if (GROW_KEY.isDown()) {
			ClientPlayNetworking.send(new ResizePayload(true));
		}
		if (SHRINK_KEY.isDown()) {
			ClientPlayNetworking.send(new ResizePayload(false));
		}
	}

	/**
	 * Minecraft already uses L to open the Advancements screen, and two actions on one key
	 * both fire. So if "Get Smaller" and "Advancements" share a key, we unbind Advancements.
	 * You can give it a new key in Options > Controls > Key Binds.
	 */
	private static void freeTheLKey(Minecraft minecraft) {
		KeyMapping advancements = minecraft.options.keyAdvancements;
		if (!SHRINK_KEY.isUnbound() && SHRINK_KEY.same(advancements)) {
			advancements.setKey(InputConstants.UNKNOWN);
			KeyMapping.resetMapping();
			minecraft.options.save();
		}
	}
}
