package villagers;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.animal.MobCow;
import net.minecraft.core.entity.animal.MobPig;
import net.minecraft.core.entity.animal.MobSheep;
import net.minecraft.core.world.World;

/**
 * How a dying mob becomes a body. The game's own death plays untouched - the red flash, the fall, the
 * puff - and when the puff clears the body is still there, as a {@link MobCorpse}: the same mob, lying
 * at the same spot and the same angle, never squared to the grid.
 *
 * Geometry, measured from the game's geo models and our carcass models:
 *  - FALLEN: where the middle of the fallen body sits relative to the mob's feet, at yaw 0 (blocks, x/z).
 *    Animals roll onto their side (the renderer's own roll); villagers fall onto their backs.
 *  - LYING: where the middle of the carcass block model sits in its cell, at facing 0 (pixels, x/z).
 */
public final class Corpses {
	private static final float[][] FALLEN = {{0.0F, -1.0F}, {-0.81F, 0.16F}, {-0.5F, 0.19F}, {-0.81F, 0.16F}};
	private static final float[][] LYING = {{8.0F, 8.0F}, {8.5F, 8.0F}, {6.0F, 7.0F}, {10.0F, 8.5F}};

	/** 0 villager (and every villager-born mob: defendors, cultists), 1 cow, 2 pig, 3 sheep, -1 none. */
	public static int kindOf(Entity e) {
		return e instanceof MobVillager ? 0 : e instanceof MobCow ? 1 : e instanceof MobPig ? 2 : e instanceof MobSheep ? 3 : -1;
	}

	/** The nearest quarter turn: the yaw the body is eased to while it falls, and the carcass facing it gives. */
	public static float settledYaw(float yaw) {
		return Math.round(yaw / 90.0F) * 90.0F;
	}

	public static int facing(float settledYaw) {
		return Math.round(settledYaw / 90.0F) & 3;
	}

	/** Where the fallen body's middle is, relative to the feet, for a yaw (the renderer's rotateY(-yaw)). */
	public static double[] fallen(int kind, float yaw) {
		double a = -Math.toRadians(yaw), x = FALLEN[kind][0], z = FALLEN[kind][1];
		return new double[]{x * Math.cos(a) + z * Math.sin(a), -x * Math.sin(a) + z * Math.cos(a)};
	}

	/** Where the carcass model's middle is in its cell, for a facing (the models' own quarter turns). */
	public static double[] lying(int kind, int facing) {
		double x = LYING[kind][0], z = LYING[kind][1];
		for (int i = 0; i < facing; i++) { double t = x; x = 16 - z; z = t; }
		return new double[]{x / 16.0, z / 16.0};
	}

	/** The cell the body comes to rest in: under the fallen body's middle if there is room, else under the feet. */
	public static int[] restingCell(World w, Mob m, float yaw) {
		double[] f = fallen(kindOf(m), yaw);
		int x = (int) Math.floor(m.x + f[0]), z = (int) Math.floor(m.z + f[1]), y = (int) Math.floor(m.y);
		if (w.getBlockId(x, y, z) == 0 || w.getBlockId(x, y + 1, z) == 0) return new int[]{x, z};
		return new int[]{(int) Math.floor(m.x), (int) Math.floor(m.z)};
	}

	/** Where the feet must be for the fallen body to lie exactly over the carcass to come. */
	public static double[] feetTarget(int kind, int cx, int cz, float yaw) {
		double[] l = lying(kind, facing(yaw)), f = fallen(kind, yaw);
		return new double[]{cx + l[0] - f[0], cz + l[1] - f[1]};
	}

	/** The moment of removal: the body stays, as an entity, exactly where and how the mob fell. */
	public static void becomeBody(Mob m) {
		MobCorpse.of(m);
	}

	private static final java.util.Set<Mob> STAND_INS = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

	/** A mob that exists only to be drawn as someone's body (see RendererCorpse). */
	public static void markStandIn(Mob m) { STAND_INS.add(m); }
	public static boolean isStandIn(Mob m) { return STAND_INS.contains(m); }

	private Corpses() {}
}
