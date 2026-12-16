package humanavatars.test;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.CameraType;

/**
 * Films the player walking in the game: frames are rendered between ticks (several per tick), so the footage plays
 * smoothly at 60 frames a second. Runs only when the HA_FILM environment variable is set.
 *
 * Scenes: walking seen side-on (strafing turns the body sideways to the camera), the same in slow motion, the same
 * in diamond armour with a sword, from behind walking then running, crouching, and walking towards the camera.
 */
@SuppressWarnings("UnstableApiUsage")
public class HumanAvatarsFilm implements FabricClientGameTest {
	private int frame;

	@Override
	public void runTest(ClientGameTestContext ctx) {
		if (System.getenv("HA_FILM") == null) return;
		ctx.getInput().resizeWindow(1280, 720);
		try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
			sp.getConnection().waitForChunksRender();
			TestServerContext s = sp.getServer();
			run(s, "time set 6000");
			run(s, "weather clear");
			run(s, "gamemode survival @a");
			ctx.runOnClient(c -> {
				c.options.fov().set(45);
				c.options.setCameraType(CameraType.THIRD_PERSON_BACK);
			});
			try {
				ctx.getInput().pressKey(InputConstants.getKey("key.keyboard.f1"));      // hide the hotbar, hand and crosshair
			} catch (Throwable t) {
				System.out.println("[humanavatars-film] could not press F1: " + t);
			}

			// 1: walking, side-on: strafing turns the body sideways, the camera follows behind
			place(ctx, sp, s, 0.5, 0.5);
			ctx.getInput().holdKey(o -> o.keyLeft);
			ctx.waitTicks(8);
			mark("side");
			film(ctx, 50, 3);
			// 2: the same, in slow motion
			mark("slow");
			film(ctx, 30, 6);
			ctx.getInput().releaseKey(o -> o.keyLeft);

			// 3: in diamond armour with a sword
			run(s, "item replace entity @a armor.head with minecraft:diamond_helmet");
			run(s, "item replace entity @a armor.chest with minecraft:diamond_chestplate");
			run(s, "item replace entity @a armor.legs with minecraft:diamond_leggings");
			run(s, "item replace entity @a armor.feet with minecraft:diamond_boots");
			run(s, "item replace entity @a weapon.mainhand with minecraft:iron_sword");
			place(ctx, sp, s, 0.5, 40.5);
			ctx.getInput().holdKey(o -> o.keyRight);
			ctx.waitTicks(8);
			mark("armour");
			film(ctx, 50, 3);
			ctx.getInput().releaseKey(o -> o.keyRight);
			run(s, "clear @a");

			// 4: from behind, walking then running
			place(ctx, sp, s, 0.5, 80.5);
			ctx.getInput().holdKey(o -> o.keyUp);
			ctx.waitTicks(6);
			mark("behind");
			film(ctx, 30, 3);
			ctx.getInput().holdKey(o -> o.keySprint);
			mark("run");
			film(ctx, 40, 3);
			ctx.getInput().releaseKey(o -> o.keySprint);
			ctx.getInput().releaseKey(o -> o.keyUp);

			// 5: crouching, side-on
			place(ctx, sp, s, 0.5, 140.5);
			ctx.getInput().holdKey(o -> o.keyShift);
			ctx.waitTicks(4);
			ctx.getInput().holdKey(o -> o.keyLeft);
			ctx.waitTicks(8);
			mark("crouch");
			film(ctx, 30, 3);
			ctx.getInput().releaseKey(o -> o.keyLeft);
			ctx.getInput().releaseKey(o -> o.keyShift);

			// 6: walking towards the camera
			ctx.runOnClient(c -> c.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			place(ctx, sp, s, 0.5, 180.5);
			ctx.getInput().holdKey(o -> o.keyUp);
			ctx.waitTicks(6);
			mark("front");
			film(ctx, 40, 3);
			ctx.getInput().releaseKey(o -> o.keyUp);
			mark("end");
		}
	}

	/** Puts the player at x, z facing north and lets the view settle. */
	private void place(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext s, double x, double z) {
		run(s, "tp @a " + x + " -60 " + z + " 180 8");
		ctx.waitTicks(12);
		sp.getConnection().waitForChunksRender();
	}

	private void film(ClientGameTestContext ctx, int ticks, int perTick) {
		for (int t = 0; t < ticks; t++) {
			ctx.waitTick();
			for (int k = 0; k < perTick; k++) {
				ctx.takeScreenshot(TestScreenshotOptions.of(String.format("film_%04d", frame++)).disableCounterPrefix().withDeltaTicks((float) k / perTick));
			}
		}
	}

	private void mark(String scene) {
		System.out.println("[humanavatars-film] scene " + scene + " starts at frame " + frame);
	}

	private static void run(TestServerContext server, String command) {
		try {
			server.runCommand(command);
		} catch (Throwable t) {
			System.out.println("[humanavatars-film] command failed: " + command + " : " + t);
		}
	}
}
