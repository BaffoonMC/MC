package humanavatars.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.CameraType;

/**
 * Films the walk in the game: frames are rendered between ticks (several per tick), so the footage plays smoothly
 * at 60 frames a second. Runs only when the HA_FILM environment variable is set.
 *
 * Scenes: a walker passing side-on; the same, closer, in slow motion; a walker in diamond armour; the player from
 * behind walking, running and crouching; the player walking towards the camera.
 */
@SuppressWarnings("UnstableApiUsage")
public class HumanAvatarsFilm implements FabricClientGameTest {
	private static final double WALK = 0.2158;     // blocks a tick, the game's walking pace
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
				hideHud(c);
				c.options.fov().set(50);
				c.options.setCameraType(CameraType.FIRST_PERSON);
			});

			// 1: a walker passing side-on, in real time
			walkBy(ctx, sp, s, "side", 0.5, 8, -5.6, 6.6, "", 3);
			// 2: closer, in slow motion
			walkBy(ctx, sp, s, "slow", 3.5, 14, -3.3, 4.3, "", 6);
			// 3: a walker in armour with a sword
			walkBy(ctx, sp, s, "armour", 0.5, 8, -5.6, 6.6,
				",equipment:{head:{id:\"minecraft:diamond_helmet\"},chest:{id:\"minecraft:diamond_chestplate\"},legs:{id:\"minecraft:diamond_leggings\"},feet:{id:\"minecraft:diamond_boots\"},mainhand:{id:\"minecraft:iron_sword\"}}", 3);

			// 4: the player from behind: walking, then running, then crouching
			run(s, "tp @a 0.5 -60 20.5 0 8");
			ctx.runOnClient(c -> c.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			ctx.waitTicks(15);
			sp.getConnection().waitForChunksRender();
			mark("behind");
			ctx.getInput().holdKey(o -> o.keyUp);
			film(ctx, 40, 3);
			ctx.getInput().holdKey(o -> o.keySprint);
			mark("run");
			film(ctx, 45, 3);
			ctx.getInput().releaseKey(o -> o.keySprint);
			ctx.getInput().releaseKey(o -> o.keyUp);
			ctx.waitTicks(15);
			ctx.getInput().holdKey(o -> o.keyShift);
			ctx.waitTicks(4);
			ctx.getInput().holdKey(o -> o.keyUp);
			mark("crouch");
			film(ctx, 30, 3);
			ctx.getInput().releaseKey(o -> o.keyUp);
			ctx.getInput().releaseKey(o -> o.keyShift);

			// 5: the player walking towards the camera
			run(s, "tp @a 0.5 -60 60.5 0 0");
			ctx.runOnClient(c -> c.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			ctx.waitTicks(15);
			sp.getConnection().waitForChunksRender();
			mark("front");
			ctx.getInput().holdKey(o -> o.keyUp);
			film(ctx, 45, 3);
			ctx.getInput().releaseKey(o -> o.keyUp);
			mark("end");
		}
	}

	/** A mannequin walking east across the view, the camera standing still and facing north. */
	private void walkBy(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext s, String name,
	                    double camZ, float pitch, double fromX, double toX, String kit, int perTick) {
		run(s, "kill @e[type=minecraft:mannequin]");
		run(s, "tp @a 0.5 -60 " + camZ + " 180 " + pitch);
		run(s, "summon minecraft:mannequin " + fromX + " -60 -4.5 {Tags:[\"walker\"],Rotation:[-90f,0f]" + kit + "}");
		ctx.waitTicks(20);
		sp.getConnection().waitForChunksRender();
		mark(name);
		int ticks = (int) Math.ceil((toX - fromX) / WALK);
		for (int t = 0; t < ticks; t++) {
			run(s, "execute as @e[tag=walker] at @s run tp @s ~" + WALK + " ~ ~ -90 0");
			ctx.waitTick();
			shots(ctx, perTick);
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

	/** Hides the hotbar and hand (the game's F1), wherever this version keeps that switch. */
	private static void hideHud(net.minecraft.client.Minecraft c) {
		Object[] owners = {c.options, c, c.gui, c.gameRenderer};
		for (Object o : owners) {
			if (o == null) continue;
			for (Class<?> k = o.getClass(); k != null && k != Object.class; k = k.getSuperclass()) {
				for (java.lang.reflect.Field f : k.getDeclaredFields()) {
					String n = f.getName().toLowerCase(java.util.Locale.ROOT);
					if (f.getType() == boolean.class && n.contains("hide") && (n.contains("gui") || n.contains("hud"))) {
						try {
							f.setAccessible(true);
							f.setBoolean(o, true);
							System.out.println("[humanavatars-film] hid the HUD with " + k.getSimpleName() + "." + f.getName());
							return;
						} catch (Exception ignored) {
						}
					}
				}
			}
		}
		System.out.println("[humanavatars-film] found no switch to hide the HUD");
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
