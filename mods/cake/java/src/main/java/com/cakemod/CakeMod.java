package com.cakemod;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.Identifier;

/**
 * START HERE. This is the mod's "main entrypoint".
 *
 * <p>When Minecraft starts, Fabric Loader reads {@code fabric.mod.json}, finds this class
 * listed under {@code "entrypoints" -> "main"}, and calls {@link #onInitialize()} once.
 * That one call is our chance to tell the game about everything the mod adds.
 *
 * <p><b>The big idea: client vs. server.</b> Minecraft is always two programs talking to
 * each other, even in single player:
 * <ul>
 *   <li>the <b>server</b> owns the truth about the world (who ate what, how big you are);</li>
 *   <li>the <b>client</b> draws the picture and reads your keyboard.</li>
 * </ul>
 * Code in {@code src/main} runs on both. Code in {@code src/client} runs only on the
 * client, and is the only place allowed to touch rendering or key presses.
 *
 * <p>How the pieces of this mod fit together:
 * <pre>
 *   eating:  CakeBlockMixin  -> CakeState.onAteSlice()  (server counts the slices)
 *   keys:    CakeModClient   -> ResizePayload -> PlayerSize.resize()  (client asks, server does)
 *   drawing: AvatarRendererMixin + LivingEntityRendererMixin  (client draws you as a cake)
 * </pre>
 */
public class CakeMod implements ModInitializer {
	/** Our mod id. It must match "id" in fabric.mod.json and the folder name under assets/. */
	public static final String MOD_ID = "cakemod";

	@Override
	public void onInitialize() {
		// 1. Make sure CakeState's static fields exist (that is what registers our saved data).
		CakeState.register();

		// 2. Tell the networking system about our custom packet, client -> server.
		//    Both sides must know the packet's id and how to turn it into bytes and back.
		PayloadTypeRegistry.serverboundPlay().register(ResizePayload.TYPE, ResizePayload.CODEC);

		// 3. Say what the server does when that packet arrives.
		//    We never trust the client with the new size; it only says "bigger" or "smaller".
		ServerPlayNetworking.registerGlobalReceiver(ResizePayload.TYPE,
				(payload, context) -> PlayerSize.resize(context.player(), payload.grow()));

		// 4. Dying keeps your size and your slices (see copyOnDeath() in CakeState), but check
		//    that a giant fits in the place where they come back to life.
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> PlayerSize.fitAfterRespawn(newPlayer));

		// 5. Every tick, let small people (cakes who have just turned back) grow to normal size.
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(PlayerSize::growBackToNormal));
	}

	/** Builds a name like "cakemod:something". Minecraft names nearly everything this way. */
	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
