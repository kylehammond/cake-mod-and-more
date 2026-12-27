package com.cakemod;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Growing and shrinking.
 *
 * <p>We do not have to invent "size" ourselves. Minecraft already has a built-in
 * <b>attribute</b> called {@code minecraft:scale} (attributes are named numbers on living
 * things: max health, movement speed, scale...). The game already saves it, sends it to
 * clients, resizes the hitbox and camera, and draws the player bigger or smaller.
 * All we do is change the number. Using what the game gives you is the best kind of modding.
 *
 * <p>Because size lives in its own attribute, it has nothing to do with being a cake.
 * That is why turning back to normal keeps your size.
 */
public final class PlayerSize {
	/** Smallest and largest size, where 1.0 is a normal player. The game itself allows 0.0625 to 16. */
	public static final double MIN_SCALE = 0.1;
	public static final double MAX_SCALE = 16.0;

	/**
	 * How much one step changes your size: 1.03 means 3% bigger. While you hold the key the
	 * client sends 20 steps a second, so holding R doubles your size in about a second.
	 */
	public static final double STEP = 1.03;

	private PlayerSize() {
	}

	/** Server side: make the player one step bigger (grow = true) or smaller (grow = false). */
	public static void resize(ServerPlayer player, boolean grow) {
		AttributeInstance scale = player.getAttribute(Attributes.SCALE);
		if (scale == null) {
			return;
		}

		// Multiply instead of add, so each step feels the same whether you are tiny or huge.
		double wanted = grow ? scale.getBaseValue() * STEP : scale.getBaseValue() / STEP;
		// clamp() keeps a number between a minimum and a maximum.
		double newScale = Math.clamp(wanted, MIN_SCALE, MAX_SCALE);
		scale.setBaseValue(newScale);

		player.sendOverlayMessage(Component.translatable("message.cakemod.size", String.format("%.2f", newScale)));
	}

	/** Copies the size from the player who died onto the freshly respawned player. */
	public static void copy(ServerPlayer from, ServerPlayer to) {
		AttributeInstance oldScale = from.getAttribute(Attributes.SCALE);
		AttributeInstance newScale = to.getAttribute(Attributes.SCALE);
		if (oldScale != null && newScale != null) {
			newScale.setBaseValue(oldScale.getBaseValue());
		}
	}
}
