package humanavatars.test;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.CameraType;
import net.minecraft.client.renderer.texture.DynamicTexture;

import java.io.InputStream;

/**
 * Films the 3D outer layer and the soft cape in the game, in the test's own skin and cape: a turn round a mannequin,
 * then the player walking and running past a camera that keeps alongside, then in an elytra, then a close look. Frames are rendered between ticks, so the
 * footage plays at 60 frames a second. Runs only when the HA_FILM environment variable is set.
 */
@SuppressWarnings("UnstableApiUsage")
public class HumanAvatarsFilm implements FabricClientGameTest {
	private int frame;

	@Override
	public void runTest(ClientGameTestContext ctx) {
		if (System.getenv("HA_FILM") == null) return;
		ctx.getInput().resizeWindow(1280, 720);
		ctx.runOnClient(c -> {
			// the player's skin is kept in memory, as a downloaded skin is; the mannequin's comes from the game's files
			try (InputStream in = c.getResourceManager().open(TestSkins.SKIN)) {
				NativeImage img = NativeImage.read(in);
				c.getTextureManager().register(TestSkins.SKIN_IN_MEMORY, new DynamicTexture(() -> "humanavatars test skin", img));
			} catch (java.io.IOException e) {
				System.out.println("[humanavatars-film] could not load the test skin: " + e);
			}
			TestSkins.active = true;
		});
		try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
			sp.getConnection().waitForChunksRender();
			TestServerContext s = sp.getServer();
			run(s, "time set 6000");
			run(s, "weather clear");
			run(s, "gamemode survival @a");
			ctx.runOnClient(c -> {
				c.options.fov().set(45);
				c.options.setCameraType(CameraType.FIRST_PERSON);
			});
			try {
				ctx.getInput().pressKey(InputConstants.getKey("key.keyboard.f1"));
			} catch (Throwable t) {
				System.out.println("[humanavatars-film] could not press F1: " + t);
			}

			// 1: a turn round a mannequin in the test skin and cape (the player stands by, unseen in first person)
			run(s, "summon minecraft:mannequin 0.5 -60 0.5 {Rotation:[0f,0f]}");
			run(s, "tp @a 0.5 -60 3.3 180 14");
			ctx.waitTicks(25);
			sp.getConnection().waitForChunksRender();
			int steps = 120;
			TestCamera.centreX = 0.5;
			TestCamera.centreZ = 0.5;
			TestCamera.radius = 2.8;
			TestCamera.eyeY = -60 + 1.62;
			TestCamera.angleStep = Math.PI * 2 / steps;
			TestCamera.pitch = 14f;
			TestCamera.mode = TestCamera.ORBIT;
			mark("turn");
			for (int i = 0; i < steps; i++) {
				TestCamera.angle = Math.PI * 2 * i / steps;
				ctx.waitTick();
				shots(ctx, 3);
			}
			TestCamera.mode = TestCamera.OFF;
			TestCamera.pitch = 4f;
			run(s, "kill @e[type=minecraft:mannequin]");

			// 2 to 4: a camera running alongside, side-on
			ctx.runOnClient(c -> {
				c.options.setCameraType(CameraType.THIRD_PERSON_BACK);
				c.options.fov().set(35);
				c.options.bobView().set(false);
				c.options.fovEffectScale().set(0.0);
			});
			TestCamera.mode = TestCamera.SIDE;

			// 2: walking, the cape swaying
			pass(ctx, sp, s, 60.5, false, 6, "walk", 66, 3);

			// 3: running, at half speed, the cape streaming out
			pass(ctx, sp, s, 110.5, true, 10, "run", 40, 6);

			// 4: an elytra instead of the cape, moving with the walk
			TestSkins.cape = false;
			run(s, "item replace entity @a armor.chest with minecraft:elytra");
			pass(ctx, sp, s, 160.5, false, 6, "elytra", 50, 3);
			run(s, "item replace entity @a armor.chest with minecraft:air");
			TestSkins.cape = true;
			TestCamera.mode = TestCamera.OFF;
			System.out.println("[humanavatars-film] side camera placed " + TestCamera.calls + " times, failed " + TestCamera.failures);

			// 5: standing still, from the front and close, to see the 3D layer
			ctx.runOnClient(c -> {
				c.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
				c.options.fov().set(30);
			});
			run(s, "tp @a 0.5 -60 210.5 0 5");
			ctx.waitTicks(15);
			sp.getConnection().waitForChunksRender();
			mark("still");
			film(ctx, 30, 3);
			mark("end");
		}
	}

	/** The player walks (or runs) north past the side camera; filmed once they are under way. */
	private void pass(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext s, double z, boolean sprint,
	                  int lead, String scene, int ticks, int perTick) {
		run(s, String.format(java.util.Locale.ROOT, "tp @a 0.5 -60 %.1f 180 0", z));
		ctx.waitTicks(12);
		sp.getConnection().waitForChunksRender();
		ctx.getInput().holdKey(o -> o.keyUp);
		if (sprint) ctx.getInput().holdKey(o -> o.keySprint);
		ctx.waitTicks(lead);
		mark(scene);
		film(ctx, ticks, perTick);
		if (sprint) ctx.getInput().releaseKey(o -> o.keySprint);
		ctx.getInput().releaseKey(o -> o.keyUp);
		ctx.waitTicks(4);
	}

	private void film(ClientGameTestContext ctx, int ticks, int perTick) {
		for (int t = 0; t < ticks; t++) {
			ctx.waitTick();
			shots(ctx, perTick);
		}
	}

	private void shots(ClientGameTestContext ctx, int perTick) {
		for (int k = 0; k < perTick; k++) {
			TestCamera.partial = (float) k / perTick;
			ctx.takeScreenshot(TestScreenshotOptions.of(String.format("film_%04d", frame++)).disableCounterPrefix().withDeltaTicks((float) k / perTick));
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
