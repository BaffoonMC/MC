package humanavatars.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;

/**
 * Opens a flat world, stands a row of mannequins (drawn as players) in front of the camera in different armour and
 * with things in their hands, then takes screenshots of them and of the player standing, walking, running and
 * crouching, so the smooth bodies can be checked without anyone playing.
 */
@SuppressWarnings("UnstableApiUsage")
public class HumanAvatarsGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext ctx) {
		if (System.getenv("HA_FILM") != null) return;
		ctx.getInput().resizeWindow(1280, 720);
		try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
			sp.getConnection().waitForChunksRender();
			TestServerContext server = sp.getServer();
			run(server, "time set 6000");
			run(server, "weather clear");
			run(server, "gamemode survival @a");
			run(server, "tp @a 0.5 -60 4.5 180 12");
			String[] kit = {
				"{Rotation:[0f,0f]}",
				"{Rotation:[0f,0f],equipment:{head:{id:\"minecraft:diamond_helmet\"},chest:{id:\"minecraft:diamond_chestplate\"},legs:{id:\"minecraft:diamond_leggings\"},feet:{id:\"minecraft:diamond_boots\"},mainhand:{id:\"minecraft:iron_sword\"}}}",
				"{Rotation:[0f,0f],equipment:{chest:{id:\"minecraft:leather_chestplate\"},legs:{id:\"minecraft:leather_leggings\"},feet:{id:\"minecraft:leather_boots\"},offhand:{id:\"minecraft:shield\"}}}",
				"{Rotation:[0f,0f],equipment:{head:{id:\"minecraft:golden_helmet\"},chest:{id:\"minecraft:iron_chestplate\"},feet:{id:\"minecraft:netherite_boots\"},mainhand:{id:\"minecraft:bow\"}}}",
				"{Rotation:[0f,0f],equipment:{mainhand:{id:\"minecraft:torch\"}}}"};
			for (int i = 0; i < kit.length; i++) run(server, "summon minecraft:mannequin " + (i * 1.6 - 2.7) + " -60 0.5 " + kit[i]);
			ctx.waitTicks(30);
			sp.getConnection().waitForChunksRender();
			ctx.takeScreenshot("01-mannequins");

			run(server, "tp @a 0.5 -60 2.5 180 30");
			ctx.waitTicks(10);
			ctx.takeScreenshot("02-mannequins-close");

			// every other style: the close row, then the player from the front and from the side
			humanavatars.HumanAvatars.Style[] styles = {humanavatars.HumanAvatars.Style.CLASSIC, humanavatars.HumanAvatars.Style.PREMIUM, humanavatars.HumanAvatars.Style.REALISTIC, humanavatars.HumanAvatars.Style.LOW_POLY, humanavatars.HumanAvatars.Style.NORMAL};
			for (humanavatars.HumanAvatars.Style st : styles) {
				String n = st.name().toLowerCase(java.util.Locale.ROOT);
				ctx.runOnClient(c -> humanavatars.HumanAvatars.setStyle(st));
				run(server, "tp @a 0.5 -60 2.5 180 30");
				ctx.runOnClient(c -> c.options.setCameraType(CameraType.FIRST_PERSON));
				ctx.waitTicks(6);
				ctx.takeScreenshot("s-" + n + "-close");
				run(server, "tp @a 0.5 -60 6.5 0 0");
				ctx.runOnClient(c -> c.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
				ctx.waitTicks(8);
				ctx.takeScreenshot("s-" + n + "-self");
				run(server, "tp @a 0.5 -60 6.5 60 10");
				ctx.waitTicks(6);
				ctx.takeScreenshot("s-" + n + "-self-angle");
				if (st == humanavatars.HumanAvatars.Style.CLASSIC) {
					run(server, "tp @a 0.5 -60 14.5 90 0");
					ctx.waitTicks(4);
					ctx.getInput().holdKey(o -> o.keyLeft);
					ctx.waitTicks(9);
					ctx.takeScreenshot("s-classic-walk-a");
					ctx.waitTicks(3);
					ctx.takeScreenshot("s-classic-walk-b");
					ctx.getInput().releaseKey(o -> o.keyLeft);
					ctx.waitTicks(6);
				}
			}
			ctx.runOnClient(c -> c.options.setCameraType(CameraType.FIRST_PERSON));
			ctx.runOnClient(c -> humanavatars.HumanAvatars.setStyle(humanavatars.HumanAvatars.Style.NORMAL));

			// the player, from the front, standing then walking towards the camera
			run(server, "tp @a 0.5 -60 6.5 0 0");
			ctx.runOnClient(c -> c.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			ctx.waitTicks(10);
			ctx.takeScreenshot("03-self-standing");
			ctx.getInput().holdKey(o -> o.keyUp);
			ctx.waitTicks(9);
			ctx.takeScreenshot("04-walk-a");
			ctx.waitTicks(2);
			ctx.takeScreenshot("05-walk-b");
			ctx.waitTicks(2);
			ctx.takeScreenshot("06-walk-c");
			ctx.getInput().releaseKey(o -> o.keyUp);
			ctx.waitTicks(10);

			// side on, walking past
			run(server, "tp @a 0.5 -60 14.5 90 0");
			ctx.runOnClient(c -> c.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			ctx.waitTicks(5);
			ctx.getInput().holdKey(o -> o.keyLeft);
			ctx.waitTicks(10);
			ctx.takeScreenshot("07-strafe-side");
			ctx.getInput().releaseKey(o -> o.keyLeft);

			// running, then crouching
			run(server, "tp @a 0.5 -60 18.5 0 0");
			ctx.waitTicks(5);
			ctx.getInput().holdKey(o -> o.keySprint);
			ctx.getInput().holdKey(o -> o.keyUp);
			ctx.waitTicks(12);
			ctx.takeScreenshot("08-run");
			ctx.getInput().releaseKey(o -> o.keyUp);
			ctx.getInput().releaseKey(o -> o.keySprint);
			ctx.waitTicks(10);
			ctx.getInput().holdKey(o -> o.keyShift);
			ctx.waitTicks(10);
			ctx.takeScreenshot("09-crouch");
			ctx.getInput().releaseKey(o -> o.keyShift);

			// first person, with an empty hand
			ctx.runOnClient(c -> c.options.setCameraType(CameraType.FIRST_PERSON));
			ctx.waitTicks(10);
			ctx.takeScreenshot("10-first-person-hand");

			// the settings: the button in Skin Customization, then the Human Avatars screen
			ctx.runOnClient(c -> c.setScreenAndShow(new net.minecraft.client.gui.screens.options.SkinCustomizationScreen(null, c.options)));
			ctx.waitTicks(5);
			ctx.takeScreenshot("11-skin-customization");
			ctx.runOnClient(c -> c.setScreenAndShow(new humanavatars.client.SettingsScreen(null)));
			ctx.waitTicks(5);
			ctx.takeScreenshot("12-settings");
			ctx.runOnClient(c -> c.setScreenAndShow(null));
		}
	}

	private static void run(TestServerContext server, String command) {
		try {
			server.runCommand(command);
		} catch (Throwable t) {
			System.out.println("[humanavatars-test] command failed: " + command + " : " + t);
		}
	}
}
