package villagers;

/** Client bookkeeping for the Sphere: which god is near, and how far the sky has bled toward it.
 *  The sphere pokes this every client tick; the sky and fog mixins and the boss bar read it. */
public final class SphereDread {
	private static MobSphere boss;
	private static long bossNano, stepNano;
	private static float level;

	public static void poke(MobSphere s) {
		boss = s;
		bossNano = System.nanoTime();
	}

	/** The nearby Sphere, or null once it is gone or stale for two seconds. */
	public static MobSphere boss() {
		if (boss != null && (boss.isRemoved() || System.nanoTime() - bossNano > 2_000_000_000L)) boss = null;
		return boss;
	}

	/** How deep the dread sits, 0..1: climbs over ~11s while an awakened Sphere is near, heals quicker. */
	public static float level() {
		long now = System.nanoTime();
		float dt = stepNano == 0 ? 0.0F : Math.min(0.1F, (now - stepNano) / 1.0E9F);
		stepNano = now;
		MobSphere b = boss();
		float target = b != null && !b.isRitual() ? 1.0F : 0.0F;
		float most = dt / (target > level ? 11.0F : 7.0F);
		level = Math.max(0.0F, Math.min(1.0F, level + Math.signum(target - level) * Math.min(most, Math.abs(target - level))));
		return level;
	}

	private static long flashNano = -1, dyingNano = -1;

	/** The white-to-red blink of the moment the eyes open; alpha fades over 1.6s. */
	public static void flash() { flashNano = System.nanoTime(); }

	public static float flashAlpha() {
		if (flashNano < 0) return 0.0F;
		float s = (System.nanoTime() - flashNano) / 1.6E9F;
		return s >= 1.0F ? 0.0F : 1.0F - s;
	}

	/** The renderer's clock for the collapse: seconds since the god began unknitting, -1 before. */
	public static void markDying() { dyingNano = System.nanoTime(); }

	public static float dyingT() { return dyingNano < 0 ? -1.0F : (System.nanoTime() - dyingNano) / 1.0E9F; }

	private SphereDread() {}
}
