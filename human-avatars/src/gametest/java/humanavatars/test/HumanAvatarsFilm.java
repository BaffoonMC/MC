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
 * then the player walking side-on and running from behind with the cape. Frames are rendered between ticks, so the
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

			// 1: a turn round a mannequin in the test skin and cape
			run(s, "summon minecraft:mannequin 0.5 -60 0.5 {Rotation:[0f,0f]}");
			run(s, "tp @a 0.5 -60 3.3 180 14");
			ctx.waitTicks(25);
			sp.getConnection().waitForChunksRender();
			mark("turn");
			int steps = 120;
			for (int i = 0; i <= steps; i++) {
				double a = Math.PI * 2 * i / steps;
				double r = 2.8, x = 0.5 + Math.sin(a) * r, z = 0.5 + Math.cos(a) * r;
				float yaw = (float) Math.toDegrees(Math.atan2(-(0.5 - x), 0.5 - z));
				run(s, String.format(java.util.Locale.ROOT, "tp @a %.4f -60 %.4f %.2f 14", x, z, yaw));
				ctx.waitTick();
				shots(ctx, 3);
			}
			run(s, "kill @e[type=minecraft:mannequin]");

			// 2: walking side-on, the cape trailing
			ctx.runOnClient(c -> c.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			run(s, "tp @a 0.5 -60 30.5 180 8");
			ctx.waitTicks(12);
			sp.getConnection().waitForChunksRender();
			ctx.getInput().holdKey(o -> o.keyLeft);
			ctx.waitTicks(8);
			mark("walk");
			film(ctx, 60, 3);
			ctx.getInput().releaseKey(o -> o.keyLeft);

			// 3: running away from the camera, the cape streaming
			run(s, "tp @a 0.5 -60 70.5 180 8");
			ctx.waitTicks(12);
			sp.getConnection().waitForChunksRender();
			ctx.getInput().holdKey(o -> o.keyUp);
			ctx.getInput().holdKey(o -> o.keySprint);
			ctx.waitTicks(10);
			mark("run");
			film(ctx, 50, 3);
			ctx.getInput().releaseKey(o -> o.keySprint);
			ctx.getInput().releaseKey(o -> o.keyUp);

			// 4: standing still, from the front and close, to see the 3D layer
			ctx.runOnClient(c -> {
				c.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
				c.options.fov().set(30);
			});
			run(s, "tp @a 0.5 -60 130.5 0 5");
			ctx.waitTicks(15);
			sp.getConnection().waitForChunksRender();
			mark("still");
			film(ctx, 30, 3);
			mark("end");
		}
	}

	private void film(ClientGameTestContext ctx, int ticks, int perTick) {
		for (int t = 0; t < ticks; t++) {
			ctx.waitTick();
			shots(ctx, perTick);
		}
	}

	private void shots(ClientGameTestContext ctx, int perTick) {
		for (int k = 0; k < perTick; k++) {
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
