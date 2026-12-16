package villagers;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.util.helper.MathHelper;
import net.minecraft.core.world.Dimension;
import net.minecraft.core.world.World;

/**
 * Getting to the Foam and back. The transporter only raises a flag; the actual world change runs from
 * the player's own tick (the same moment a vanilla portal fires), and the game's portal-placing step is
 * replaced with ours: into the Foam you land on the floor of the cell below where you stood, and back
 * out you return to the spot you left from.
 */
public final class Travel {
	private Travel() {}

	/** Set by the transporter (or the packing slip), consumed by the player's next tick. */
	public static volatile boolean pending;
	/** Where that one goes: the Foam, or the Cardboard. Used again inside it, it brings you home. */
	public static volatile Dimension pendingTo;
	private static long lastUse;
	/** When the player last arrived somewhere (ms): a box portal waits till they've stepped out of it. */
	public static volatile long lastArrival;
	/** Where the player last left the Overworld from (this session only). */
	private static double[] home;

	public static boolean request() { return request(Flaying.foamDim); }

	public static boolean request(Dimension to) {
		long now = System.currentTimeMillis();
		if (now - lastUse < 1500 || to == null) return false;
		lastUse = now;
		pendingTo = to;
		pending = true;
		return true;
	}

	/** Leaving the Overworld: remember where from, to come back to it. */
	public static void leaving(Entity e, boolean fromAway) {
		if (!fromAway) home = new double[]{e.x, e.y, e.z};
	}

	static boolean ours(Dimension d) { return d != null && (d == Flaying.foamDim || d == Cardboard.dim || d == Grid.dim); }

	/** Called in place of the vanilla portal search. Returns true if it handled the arrival. */
	public static boolean arrive(World world, Entity e, Dimension from, Dimension to) {
		if (!ours(from) && !ours(to)) return false;
		try {
			if (to == Grid.dim) {
				Grid.arrive(e);
			} else if (to == Cardboard.dim) {                                      // posted: on top of a pile of boxes
				double[] at = Cardboard.landing(world.getRandomSeed(), e.x, e.z);
				e.moveTo(at[0], at[1] + e.heightOffset + 0.01, at[2], e.yRot, 0.0F);
				Cardboard.returnBox(world, at[0], at[1], at[2]);
			} else if (to == Flaying.foamDim) {
				Foam.Cell c = Foam.cellAt(world.getRandomSeed(), MathHelper.floor(e.x), MathHelper.floor(e.z));
				int x = c.x + 5, z = c.z;                       // a few steps off the centre line, clear of the sun
				int y = c.y - 4;
				while (y > 2 && world.getBlockId(x, y, z) == 0) y--;
				int feet = y + 1;
				for (int k = 0; k < 2; k++) world.setBlockWithNotify(x, feet + k, z, 0);   // never arrive inside something
				e.moveTo(x + 0.5, feet + e.heightOffset + 0.01, z + 0.5, e.yRot, 0.0F);
			} else {
				double x = e.x, z = e.z, y;
				if (home != null) { x = home[0]; y = home[1]; z = home[2]; }
				else y = world.getHeightValue(MathHelper.floor(x), MathHelper.floor(z)) + e.heightOffset + 0.01;
				e.moveTo(x, y, z, e.yRot, 0.0F);
			}
			e.xd = e.yd = e.zd = 0;
			e.fallDistance = 0;
			lastArrival = System.currentTimeMillis();
		} catch (Throwable t) {
			System.out.println("[btavillagers] arrival failed: " + t);
		}
		return true;
	}
}
