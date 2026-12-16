package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.entity.player.PlayerLocal;
import net.minecraft.client.option.GameSettings;

/**
 * In the Grid you see yourself from behind (the game's own third-person view, set for you as you arrive and put back
 * as it was when you leave), and for a couple of seconds after you arrive, blue sparks crackle round your outline.
 */
@Environment(EnvType.CLIENT)
public final class GridView {
	private GridView() {}
	private static boolean active;
	private static int before;
	private static long arrived;

	public static void tick(PlayerLocal p) {
		boolean in = p.world != null && Grid.dim != null && p.world.dimension == Grid.dim;
		if (in && !active) {
			active = true; arrived = System.currentTimeMillis();
			Integer v = GameSettings.THIRD_PERSON_VIEW.value; before = v == null ? 0 : v;
		}
		if (in) {
			Integer v = GameSettings.THIRD_PERSON_VIEW.value;
			if (v == null || v == 0) GameSettings.THIRD_PERSON_VIEW.set(1);         // never through your own eyes here
			long since = System.currentTimeMillis() - arrived;
			if (since < 2200) {                                                       // the crackle of arriving
				java.util.Random r = p.world.rand;
				for (int i = 0; i < 6; i++) {
					double a = r.nextDouble() * Math.PI * 2, h = r.nextDouble() * 1.9;
					double rad = 0.35 + r.nextDouble() * 0.15;
					p.world.spawnParticle(r.nextInt(3) == 0 ? "portal" : "blueflame", p.x + Math.cos(a) * rad, p.y - p.heightOffset + h, p.z + Math.sin(a) * rad,
						0.0, 0.01, 0.0, 0, false);
				}
			}
		} else if (active) {
			active = false;
			GameSettings.THIRD_PERSON_VIEW.set(before);
		}
	}
}
