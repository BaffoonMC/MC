package villagers;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.PlayerLocal;
import net.minecraft.core.sound.SoundCategory;
import net.minecraft.core.world.Dimension;
import net.minecraft.core.world.World;

/**
 * The air of an abandoned village, on the client. Every tick it knows how near you are to the nearest one (worked
 * out from the seed, like /locate - so it is there before you can see a single roof), and from that:
 *  - level(): 0..1, how thick the fog and how grey the sky (the fog and sky mixins read it), easing in over seconds;
 *  - silence: no music starts while you are in one, and any playing stops as you walk in;
 *  - the soundscape: wind under everything, a shutter or door creaking somewhere off in the fog, now and then the
 *    cult's chant from far away with no clear direction;
 *  - the moment you walk in: a low drone and a line on the screen, once per village per visit.
 */
public final class VillageDread {
	private VillageDread() {}

	private static final double FULL = 40.0, NONE = 85.0, INSIDE = 50.0;   // blocks from the village centre
	private static float level, target;
	private static double dist = Double.MAX_VALUE;
	private static int cx = Integer.MIN_VALUE, cz;
	private static int lastCx = Integer.MIN_VALUE, lastCz;
	private static boolean inside;
	private static int scan, windIn, creakIn, chantIn;
	private static long titleNano = -1;
	public static final String TITLE = "It's very quiet here.";

	public static float level() { return level; }
	public static boolean inside() { return inside; }

	/** 0..1 for the arrival line: fades in 1.5 s, holds, fades out by 6.5 s. */
	public static float titleAlpha() {
		if (titleNano < 0) return 0.0F;
		float s = (System.nanoTime() - titleNano) / 1.0E9F;
		if (s > 6.5F) { titleNano = -1; return 0.0F; }
		return s < 1.5F ? s / 1.5F : s < 4.5F ? 1.0F : 1.0F - (s - 4.5F) / 2.0F;
	}

	public static void tick(PlayerLocal p) {
		Minecraft mc = Minecraft.getMinecraft();
		World w = p.world;
		if (w == null || w.dimension != Dimension.OVERWORLD || mc == null || mc.sndManager == null) { target = 0; ease(); inside = false; return; }
		if (--scan <= 0) { scan = 10; find(w, p); }                 // the plan lookups are cheap but needn't run every tick
		else if (cx != Integer.MIN_VALUE) dist = Math.hypot(p.x - cx, p.z - cz);
		target = dist <= FULL ? 1.0F : dist >= NONE ? 0.0F : (float) ((NONE - dist) / (NONE - FULL));
		ease();

		boolean was = inside;
		inside = dist < INSIDE;
		if (inside && !was && (cx != lastCx || cz != lastCz)) {    // walking in: once per village, until you've been elsewhere
			lastCx = cx; lastCz = cz;
			mc.sndManager.stopMusic();
			mc.sndManager.playSound("btavillagers:village_sting", SoundCategory.WORLD_SOUNDS, 0.9F, 1.0F);
			titleNano = System.nanoTime();
		}
		if (dist > NONE * 2) { lastCx = Integer.MIN_VALUE; }        // gone well away: it can greet you again next time
		if (level > 0.5F && mc.sndManager.ticksBeforeMusic < 2400) mc.sndManager.ticksBeforeMusic = 2400;   // and no music in it

		if (level < 0.25F) return;
		java.util.Random r = p.world.rand;
		if (--windIn <= 0) {                                          // the wind bed, laid end to end (it is 11 s long)
			windIn = 200;
			mc.sndManager.playSound("btavillagers:village_wind", SoundCategory.WEATHER_SOUNDS, 0.55F * level, 0.9F + r.nextFloat() * 0.15F);
		}
		if (--creakIn <= 0) {                                         // somewhere off in the fog
			creakIn = 120 + r.nextInt(180);
			double a = r.nextDouble() * Math.PI * 2, d = 8 + r.nextDouble() * 14;
			mc.sndManager.playSoundAt("btavillagers:village_creak", SoundCategory.WORLD_SOUNDS,
				(float) (p.x + Math.cos(a) * d), (float) (p.y + 1), (float) (p.z + Math.sin(a) * d), 0.8F * level, 0.85F + r.nextFloat() * 0.3F);
		}
		if (--chantIn <= 0) {                                         // and further off than that
			chantIn = 600 + r.nextInt(700);
			double a = r.nextDouble() * Math.PI * 2, d = 28 + r.nextDouble() * 14;
			mc.sndManager.playSoundAt("btavillagers:village_chant_far", SoundCategory.WORLD_SOUNDS,
				(float) (p.x + Math.cos(a) * d), (float) (p.y + 2), (float) (p.z + Math.sin(a) * d), 1.0F * level, 0.85F + r.nextFloat() * 0.15F);
		}
	}

	private static void ease() {
		float step = target > level ? 1.0F / 140.0F : 1.0F / 90.0F;   // ~7 s to close in, ~4.5 s to lift
		level = Math.max(0.0F, Math.min(1.0F, level + Math.signum(target - level) * Math.min(step, Math.abs(target - level))));
	}

	/** The nearest abandoned village among this region and the ones around it. */
	private static void find(World w, PlayerLocal p) {
		int bx = (int) Math.floor(p.x), bz = (int) Math.floor(p.z);
		int rx = VillagePlan.regionOf(bx >> 4), rz = VillagePlan.regionOf(bz >> 4);
		double best = Double.MAX_VALUE; int bxC = Integer.MIN_VALUE, bzC = 0;
		for (int dx = -1; dx <= 1; dx++)
			for (int dz = -1; dz <= 1; dz++) {
				VillagePlan v;
				try { v = VillageGen.plan(w, rx + dx, rz + dz); } catch (Throwable t) { v = null; }
				if (v == null || !v.abandoned) continue;
				double d = Math.hypot(p.x - v.centerX(), p.z - v.centerZ());
				if (d < best) { best = d; bxC = v.centerX(); bzC = v.centerZ(); }
			}
		dist = best; cx = bxC; cz = bzC;
	}
}
