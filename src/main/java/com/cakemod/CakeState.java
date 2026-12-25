package com.cakemod;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

/**
 * The rules of the mod: how many cakes you have eaten, and whether that makes you a cake.
 *
 * <p>We only store ONE number per player: the cake count. "Am I a cake?" is worked out
 * from that number every time somebody asks. Storing less means fewer ways for the data
 * to get out of step with itself.
 */
public final class CakeState {
	/** How many cakes it takes to transform the first time. Try changing it! */
	public static final int CAKES_TO_TRANSFORM = 9;

	/**
	 * A "data attachment": a piece of our own data glued onto a vanilla object (here, a player).
	 * Fabric API does the boring parts for us, and each builder line switches one of them on:
	 */
	public static final AttachmentType<Integer> CAKES_EATEN = AttachmentRegistry.create(
			CakeMod.id("cakes_eaten"),
			builder -> builder
					// Save it in the world file, so it survives quitting the game.
					// A Codec describes how to write a value to disk and read it back.
					.persistent(Codec.INT)
					// Keep it when the player dies and respawns.
					.copyOnDeath()
					// Send it from the server to every client that can see the player, so
					// everybody's game knows to draw them as a cake. A StreamCodec is like
					// a Codec, but for sending over the network instead of saving to disk.
					.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all()));

	private CakeState() {
	}

	/** Called once at startup. Just running this method makes Java load the class and its fields. */
	public static void register() {
	}

	/** How many cakes this player has eaten. Works on the server and on the client. */
	public static int cakesEaten(Entity entity) {
		return entity.getAttachedOrElse(CAKES_EATEN, 0);
	}

	/**
	 * Is this player a cake right now?
	 *
	 * <p>Cake number 9 turns you into a cake. Number 10 turns you back, 11 makes you a cake
	 * again, and so on. So after the 9th cake you are a cake whenever the number of cakes
	 * past 9 is even: (9-9)=0 cake, (10-9)=1 normal, (11-9)=2 cake... The % operator gives
	 * the remainder of a division, and "remainder 0 when divided by 2" means even.
	 */
	public static boolean isCake(Entity entity) {
		int eaten = cakesEaten(entity);
		return eaten >= CAKES_TO_TRANSFORM && (eaten - CAKES_TO_TRANSFORM) % 2 == 0;
	}

	/** Server side: the player just ate some cake. Called from CakeBlockMixin. */
	public static void onAteCake(ServerPlayer player) {
		boolean wasCake = isCake(player);
		int eaten = cakesEaten(player) + 1;
		player.setAttached(CAKES_EATEN, eaten);
		boolean isCake = isCake(player);

		// Tell the player what happened, in the small text above the hotbar.
		// Component.translatable looks the text up in assets/cakemod/lang/en_us.json.
		if (isCake) {
			player.sendOverlayMessage(Component.translatable("message.cakemod.became_cake"));
		} else if (wasCake) {
			player.sendOverlayMessage(Component.translatable("message.cakemod.became_normal"));
		} else {
			player.sendOverlayMessage(Component.translatable("message.cakemod.progress", eaten, CAKES_TO_TRANSFORM));
		}

		// A little "ding" whenever you change shape. Passing null as the first argument
		// means "everyone nearby hears it, including the player".
		if (isCake != wasCake) {
			player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, isCake ? 1.6F : 0.8F);
		}
	}
}
