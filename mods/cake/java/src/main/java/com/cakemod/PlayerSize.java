package com.cakemod;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/**
 * Growing and shrinking.
 *
 * <p>We do not have to invent "size" ourselves. Minecraft already has a built-in
 * <b>attribute</b> called {@code minecraft:scale} (attributes are named numbers on living
 * things: max health, movement speed, scale...). The game already saves it, sends it to
 * clients, resizes the hitbox and camera, and draws the player bigger or smaller.
 * All we do is change the number. Using what the game gives you is the best kind of modding.
 *
 * <p>There are two rules on top: only a cake can be smaller than a normal player, and you
 * never grow into a block.
 */
public final class PlayerSize {
	/** The size of a normal player, and the smallest a person can be. */
	public static final double NORMAL_SCALE = 1.0;

	/** Smallest size for a cake, and largest size for anybody. The game itself allows 0.0625 to 16. */
	public static final double MIN_SCALE = 0.1;
	public static final double MAX_SCALE = 16.0;

	/**
	 * How much one step changes your size: 1.03 means 3% bigger. While you hold the key the
	 * client sends 20 steps a second, so holding R doubles your size in about a second.
	 */
	public static final double STEP = 1.03;

	private PlayerSize() {
	}

	/** Server side: the player is holding R (grow = true) or L (grow = false). Change size by one step. */
	public static void resize(ServerPlayer player, boolean grow) {
		double size = getSize(player);
		// Being smaller than normal is only for cakes.
		double smallest = CakeState.isCake(player) ? MIN_SCALE : NORMAL_SCALE;

		if (!grow && size <= smallest) {
			player.sendOverlayMessage(Component.translatable(
					smallest == NORMAL_SCALE ? "message.cakemod.only_cakes_shrink" : "message.cakemod.size", format(size)));
			return;
		}

		// Multiply instead of add, so each step feels the same whether you are tiny or huge.
		double wanted = grow ? Math.min(size * STEP, MAX_SCALE) : Math.max(size / STEP, smallest);
		if (setSize(player, wanted)) {
			player.sendOverlayMessage(Component.translatable("message.cakemod.size", format(wanted)));
		} else {
			player.sendOverlayMessage(Component.translatable("message.cakemod.no_room"));
		}
	}

	/**
	 * Server side, every tick: a small cake who has turned back into a person grows back to
	 * normal, a step at a time. If there is no room yet, they wait until there is.
	 */
	public static void growBackToNormal(ServerPlayer player) {
		double size = getSize(player);
		if (size >= NORMAL_SCALE || CakeState.isCake(player)) {
			return;
		}
		boolean grew = setSize(player, Math.min(size * STEP, NORMAL_SCALE));
		// Once every 2 seconds is enough to say why nothing is happening.
		if (!grew && player.tickCount % 40 == 0) {
			player.sendOverlayMessage(Component.translatable("message.cakemod.no_room"));
		}
	}

	/**
	 * Minecraft keeps your size when you respawn, but a giant may not fit where they wake up.
	 * So start from normal, and only go back to the old size if there is room.
	 */
	public static void fitAfterRespawn(ServerPlayer player) {
		double size = getSize(player);
		setSize(player, NORMAL_SCALE);
		setSize(player, size);
	}

	/**
	 * Changes the size, but only if the new body fits. Returns false, and changes nothing, if not.
	 *
	 * <p>Why check? A bigger body can reach into the block next to you, and then you can walk
	 * into it and suffocate. For animals Minecraft shuffles them out of the way by itself
	 * (see {@code Entity.refreshDimensions}), but it skips players, so we do it here.
	 */
	private static boolean setSize(ServerPlayer player, double newSize) {
		AttributeInstance scale = player.getAttribute(Attributes.SCALE);
		if (scale == null) {
			return false;
		}
		double oldSize = scale.getBaseValue();
		EntityDimensions oldBody = player.getDimensions(player.getPose());

		scale.setBaseValue(newSize);
		player.refreshDimensions(); // resize the body now, not at the next tick, so we can check it

		// Getting smaller always fits: the new body is inside the old one.
		if (newSize <= oldSize || fits(player)) {
			return true;
		}

		// Up against something? Move away from it by as much as we grew, if there is space there.
		Vec3 oldPosition = player.position();
		if (!player.isPassenger() && player.fudgePositionAfterSizeChange(oldBody) && fits(player)) {
			// Your own game decides where you are, so it has to be told. The "relatives" are the
			// things to leave alone: which way you look and how fast you are moving.
			player.connection.teleport(new PositionMoveRotation(player.position(), Vec3.ZERO, 0.0F, 0.0F),
					Relative.union(Relative.DELTA, Relative.ROTATION));
			return true;
		}

		// No room at all: put everything back.
		scale.setBaseValue(oldSize);
		player.refreshDimensions();
		player.setPos(oldPosition);
		return false;
	}

	/** True if no block is inside the player's body. The tiny deflate lets you touch blocks. */
	private static boolean fits(ServerPlayer player) {
		return player.noPhysics || player.level().noBlockCollision(player, player.getBoundingBox().deflate(1.0E-5));
	}

	private static double getSize(ServerPlayer player) {
		return player.getAttributeBaseValue(Attributes.SCALE);
	}

	private static String format(double size) {
		return String.format("%.2f", size);
	}
}
