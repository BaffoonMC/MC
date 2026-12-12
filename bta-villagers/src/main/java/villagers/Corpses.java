package villagers;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.animal.MobCow;
import net.minecraft.core.entity.animal.MobPig;
import net.minecraft.core.entity.animal.MobSheep;
import net.minecraft.core.world.World;
import net.minecraft.core.world.pos.TilePos;

/**
 * How a dying mob becomes its carcass without a seam. It is allowed to finish falling; while it falls
 * it is turned to the nearest quarter and slid until its fallen body lies exactly where the carcass block
 * will draw it; then, as the game removes it, the block takes its place - no puff, no jump, no snap.
 *
 * Geometry, measured from the game's geo models and our carcass models:
 *  - FALLEN: where the middle of the fallen body sits relative to the mob's feet, at yaw 0 (blocks, x/z).
 *    Animals roll onto their side (the renderer's own roll); villagers fall onto their backs.
 *  - LYING: where the middle of the carcass model sits in its cell, at facing 0 (pixels, x/z).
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

	/** The moment of removal: the carcass block takes the body's place, with a thud and a little blood. */
	public static void becomeBody(Mob m, int cx, int cz, float yaw) {
		World w = m.world;
		int kind = kindOf(m);
		double px = cx + 0.5, pz = cz + 0.5;
		switch (kind) {
			case 0: Flaying.placeCarcass(w, px, m.y, pz, yaw); break;
			case 1: Flaying.placeCowCarcass(w, px, m.y, pz, yaw); break;
			case 2: Flaying.placePigCarcass(w, px, m.y, pz, yaw); break;
			case 3:
				MobSheep s = (MobSheep) m;
				Flaying.placeSheepCarcass(w, px, m.y, pz, yaw, s.getFleeceColor().blockMeta, !s.getSheared());
				break;
			default: return;
		}
		w.playSoundEffect(null, net.minecraft.core.sound.SoundCategory.WORLD_SOUNDS, px, m.y, pz,
			"btavillagers:body_thud", 0.9F, 0.85F + w.rand.nextFloat() * 0.2F);
		splatter(w, cx, (int) Math.floor(m.y), cz);
	}

	/** A little blood on the floor beside the body: one or two splats in free cells around it, which fade in time. */
	private static void splatter(World w, int cx, int y, int cz) {
		if (Flaying.bloodSplat == null) return;
		int[][] around = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, -1}, {1, -1}, {-1, 1}};
		int want = 1 + w.rand.nextInt(2), done = 0;
		for (int i = 0; i < around.length && done < want; i++) {
			int[] d = around[(i + w.rand.nextInt(around.length)) % around.length];
			int x = cx + d[0], z = cz + d[1];
			for (int dy : new int[]{0, -1, 1}) {
				int yy = y + dy;
				if (w.getBlockId(x, yy, z) != 0 || !w.isBlockNormalCube(new TilePos(x, yy - 1, z))) continue;
				w.setBlockAndMetadataWithNotify(x, yy, z, Flaying.bloodSplat.id(), w.rand.nextInt(4));
				done++;
				break;
			}
		}
	}

	private Corpses() {}
}
