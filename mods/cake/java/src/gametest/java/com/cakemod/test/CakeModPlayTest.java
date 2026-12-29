package com.cakemod.test;

import com.cakemod.CakeState;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;

/**
 * A robot that plays the mod. {@code ./mc runClientGameTest} opens the real game, makes a world,
 * holds down the real R, L and W keys, and checks what happened to the player.
 *
 * <p>Each check that fails is collected, and they are all reported together at the end.
 */
public class CakeModPlayTest implements FabricClientGameTest {
	private static final int GROW = InputConstants.KEY_R;
	private static final int SHRINK = InputConstants.KEY_L;
	private static final int WALK = InputConstants.KEY_W;

	private final StringBuilder failures = new StringBuilder();
	private ClientGameTestContext game;
	private TestSingleplayerContext world;

	@Override
	public void runTest(ClientGameTestContext context) {
		game = context;
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			world = singleplayer;
			command("gamemode survival @a");
			personCannotShrink();
			cakeBesideAWall();
			cakeInALowTunnel();
			smallCakeTurnsBack();
			eatingCountsSlices();
			respawningInANarrowGap();
			respawningInTheOpen();
		}
		if (!failures.isEmpty()) {
			throw new AssertionError("Failed:\n" + failures);
		}
	}

	private void personCannotShrink() {
		start(0);
		hold(SHRINK, 30);
		check("a person cannot get smaller than normal", size() == 1.0);
		hold(GROW, 20);
		check("a person can grow", size() > 1.5);
		hold(SHRINK, 60);
		check("a grown person can shrink back to normal", size() == 1.0);
	}

	/** The bug: shrink, walk up to a wall, and grow while still pushing against it. */
	private void cakeBesideAWall() {
		start(63);
		command("fill -8 -60 3 8 -40 6 stone"); // the wall's face is at z = 3
		hold(SHRINK, 90);
		check("a cake can get small", size() < 0.2);
		game.getInput().holdKey(WALK);
		game.waitTicks(40);
		stayedOutOfBlocks("walking into a wall while small");
		game.getInput().holdKey(GROW);
		for (int i = 0; i < 100; i++) {
			game.waitTick();
			stayedOutOfBlocks("growing beside a wall");
		}
		game.getInput().releaseKey(GROW);
		game.getInput().releaseKey(WALK);
		game.waitTicks(20);
		check("a cake can grow beside a wall", size() > 1.0);
		unhurt("growing beside a wall");
	}

	private void cakeInALowTunnel() {
		start(63);
		hold(SHRINK, 90);
		command("fill -1 -61 -1 1 -59 1 stone outline"); // a hole exactly one block big, with a roof
		hold(GROW, 100);
		stayedOutOfBlocks("growing in a hole");
		check("growing stops when the hole is full, at " + size(), size() > 0.4 && size() < 0.7);
		game.waitTicks(20);
		unhurt("growing in a hole");
	}

	private void smallCakeTurnsBack() {
		start(63);
		hold(SHRINK, 90);
		command("fill -1 -61 -1 1 -59 1 stone outline");
		setSlices(70);
		game.waitTicks(100);
		stayedOutOfBlocks("turning back in a hole");
		check("a person with no room waits", size() < 1.0);
		unhurt("turning back in a hole");
		command("fill -1 -60 -1 1 -59 1 air");
		game.waitTicks(100);
		check("a person grows back to normal once there is room", size() == 1.0);
	}

	/** Right-clicks a real cake until it is gone, starting 1 slice short of 9 whole cakes. */
	private void eatingCountsSlices() {
		start(62);
		command("setblock 0 -60 1 cake");
		command("tp @a 0.9 -60 -0.5 0 45"); // aim at the side that is eaten last
		game.waitTicks(5);
		check("62 slices is not a cake", !isCake());
		game.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		game.waitTicks(5);
		check("slice 63 makes you a cake", isCake());
		game.getInput().holdMouseFor(InputConstants.MOUSE_BUTTON_RIGHT, 40);
		game.waitTicks(5);
		check("a cake has 7 slices, slices " + slices(), slices() == 69 && isCake());
		command("setblock 0 -60 1 cake");
		game.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		game.waitTicks(5);
		check("the 10th whole cake turns you back", !isCake());
	}

	private void respawningInANarrowGap() {
		start(0);
		command("setworldspawn 0 -60 0");
		command("spawnpoint @a 0 -60 0");
		command("gamerule respawn_radius 0");
		hold(GROW, 35);
		check("grown before dying", size() > 2.0);
		command("fill -4 -60 -4 4 -57 4 stone");
		command("fill 0 -60 0 0 -59 0 air"); // a gap a normal person just fits in
		command("kill @a");
		game.waitTicks(20);
		game.runOnClient(minecraft -> minecraft.player.respawn());
		game.setScreen(() -> null);
		game.waitTicks(80);
		stayedOutOfBlocks("respawning in a narrow gap");
		unhurt("respawning in a narrow gap");
		check("back to normal size where the big size does not fit", size() == 1.0);
	}

	private void respawningInTheOpen() {
		start(63);
		hold(SHRINK, 30);
		double before = size();
		command("kill @a");
		game.waitTicks(20);
		game.runOnClient(minecraft -> minecraft.player.respawn());
		game.setScreen(() -> null);
		game.waitTicks(40);
		check("size and shape survive dying", size() == before && isCake());
	}

	// --- helpers ---

	/** An empty world, a normal-sized player in the middle facing the wall, and this many slices eaten. */
	private void start(int slices) {
		command("fill -10 -60 -10 10 -40 10 air");
		setSlices(slices);
		onPlayer(player -> {
			player.getAttribute(Attributes.SCALE).setBaseValue(1.0);
			player.setHealth(player.getMaxHealth());
			player.getFoodData().setFoodLevel(10); // too hungry to heal, so any damage shows
			return null;
		});
		command("tp @a 0.5 -60 0.5 0 0");
		game.waitTicks(10);
	}

	private void hold(int key, int ticks) {
		game.getInput().holdKeyFor(key, ticks);
		game.waitTicks(3);
	}

	private void command(String command) {
		world.getServer().runCommand(command);
		game.waitTick();
	}

	private <T> T onPlayer(Function<ServerPlayer, T> question) {
		return world.getServer().computeOnServer(server -> question.apply(server.getPlayerList().getPlayers().getFirst()));
	}

	private void setSlices(int slices) {
		onPlayer(player -> player.setAttached(CakeState.SLICES_EATEN, slices));
	}

	private int slices() {
		return onPlayer(CakeState::slicesEaten);
	}

	private boolean isCake() {
		return onPlayer(CakeState::isCake);
	}

	private double size() {
		return onPlayer(player -> player.getAttributeBaseValue(Attributes.SCALE));
	}

	private void unhurt(String when) {
		float health = onPlayer(ServerPlayer::getHealth);
		check("not hurt while " + when + ", health " + health, health == 20.0F);
	}

	/** Is any of your body inside a block, according to the server? */
	private void stayedOutOfBlocks(String when) {
		check("not inside a block while " + when, onPlayer(player -> {
			AABB body = player.getBoundingBox().deflate(1.0E-4);
			return player.level().noBlockCollision(player, body) && !player.isInWall();
		}));
	}

	private void check(String what, boolean ok) {
		String line = (ok ? "PASS " : "FAIL ") + what;
		System.out.println("[cakemod test] " + line);
		if (!ok && failures.indexOf(line) < 0) {
			failures.append(line).append('\n');
		}
	}
}
