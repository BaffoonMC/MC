package villagers;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The smooth inner skin of one Foam cell: a sphere cut into roughly block-sized quads (a cube projected
 * onto the sphere, so there are no poles and no seams). Every quad is handed to exactly one block of the
 * cell's skin layer - the block its centre falls in, pushed a little outward - and that block draws it.
 * Break the block and its patch of skin goes with it.
 *
 * Pure arithmetic: used by the client model, and testable without the game.
 */
public final class FoamMesh {
	/** The skin is drawn this far inside the cell's radius, so it sits about where your feet do. */
	public static final double INSET = 0.4;
	/** A quad belongs to the block this far outside the radius along its direction. */
	static final double OWN = 0.9;
	/** Floats per quad: 4 corners (x, y, z relative to the cell centre), light sample block (x, y, z, absolute), shade. */
	public static final int STRIDE = 16;
	public static final float[] NONE = new float[0];

	public final Foam.Cell cell;
	private final Map<Long, float[]> byBlock = new HashMap<>();
	public int quadCount;

	static long key(int x, int y, int z) {
		return ((long) (x + 30000000) << 36) | ((long) (z + 30000000) << 10) | (y & 1023);
	}

	/** The quads block (x, y, z) draws, or {@link #NONE}. */
	public float[] at(int x, int y, int z) {
		float[] q = byBlock.get(key(x, y, z));
		return q == null ? NONE : q;
	}

	private static double[] dir(int face, double u, double v) {
		double s = (face & 1) == 0 ? 1 : -1;
		double x, y, z;
		switch (face >> 1) {
			case 0: x = s; y = u; z = v; break;
			case 1: x = u; y = s; z = v; break;
			default: x = u; y = v; z = s; break;
		}
		double l = Math.sqrt(x * x + y * y + z * z);
		return new double[]{x / l, y / l, z / l};
	}

	public FoamMesh(Foam.Cell c) {
		this.cell = c;
		double cx = c.x + 0.5, cy = c.y + 0.5, cz = c.z + 0.5;
		double rs = c.r - INSET;
		int n = (int) Math.ceil(Math.PI / 2 * c.r);
		double[] t = new double[n + 1];
		for (int i = 0; i <= n; i++) t[i] = Math.tan(-Math.PI / 4 + (Math.PI / 2) * i / n);   // equal-angle spacing
		Map<Long, java.util.List<float[]>> tmp = new HashMap<>();
		for (int f = 0; f < 6; f++)
			for (int i = 0; i < n; i++)
				for (int j = 0; j < n; j++) {
					double[][] d = {dir(f, t[i], t[j]), dir(f, t[i + 1], t[j]), dir(f, t[i + 1], t[j + 1]), dir(f, t[i], t[j + 1])};
					double mx = d[0][0] + d[1][0] + d[2][0] + d[3][0], my = d[0][1] + d[1][1] + d[2][1] + d[3][1], mz = d[0][2] + d[1][2] + d[2][2] + d[3][2];
					double ml = Math.sqrt(mx * mx + my * my + mz * mz);
					mx /= ml; my /= ml; mz /= ml;
					// the visible side must face the centre: counter-clockwise as seen from inside
					double ax = d[1][0] - d[0][0], ay = d[1][1] - d[0][1], az = d[1][2] - d[0][2];
					double bx = d[2][0] - d[0][0], by = d[2][1] - d[0][1], bz = d[2][2] - d[0][2];
					double nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
					boolean flip = nx * mx + ny * my + nz * mz > 0;      // normal points outward: reverse it
					float[] q = new float[STRIDE];
					for (int k = 0; k < 4; k++) {
						double[] p = d[flip ? 3 - k : k];
						q[k * 3] = (float) (p[0] * rs);
						q[k * 3 + 1] = (float) (p[1] * rs);
						q[k * 3 + 2] = (float) (p[2] * rs);
					}
					q[12] = (float) Math.floor(cx + mx * (c.r - 2.2));
					q[13] = (float) Math.floor(cy + my * (c.r - 2.2));
					q[14] = (float) Math.floor(cz + mz * (c.r - 2.2));
					// inward normal is -m: floors (normal up) are brightest, ceilings darkest, like vanilla faces
					q[15] = (float) (0.74 - 0.26 * my + 0.05 * Math.abs(mz) - 0.05 * Math.abs(mx));
					int ox = (int) Math.floor(cx + mx * (c.r + OWN)), oy = (int) Math.floor(cy + my * (c.r + OWN)), oz = (int) Math.floor(cz + mz * (c.r + OWN));
					tmp.computeIfAbsent(key(ox, oy, oz), kk -> new java.util.ArrayList<>()).add(q);
					quadCount++;
				}
		for (Map.Entry<Long, java.util.List<float[]>> e : tmp.entrySet()) {
			float[] all = new float[e.getValue().size() * STRIDE];
			int o = 0;
			for (float[] q : e.getValue()) { System.arraycopy(q, 0, all, o, STRIDE); o += STRIDE; }
			byBlock.put(e.getKey(), all);
		}
	}

	public java.util.Set<Long> owners() { return byBlock.keySet(); }

	// ---- lookup from a block position ----

	private static final Map<Long, FoamMesh> CACHE = new LinkedHashMap<Long, FoamMesh>(16, 0.75F, true) {
		@Override protected boolean removeEldestEntry(Map.Entry<Long, FoamMesh> e) { return size() > 12; }
	};
	private static long cacheSeed;

	/** The mesh of the cell whose skin layer contains block (x, y, z), or null if the block is not part of any cell's skin. */
	public static synchronized FoamMesh forBlock(long seed, int x, int y, int z) {
		if (seed != cacheSeed) { CACHE.clear(); cacheSeed = seed; }
		int gi = Math.floorDiv(x, Foam.GRID), gk = Math.floorDiv(z, Foam.GRID);
		for (int a = -1; a <= 1; a++)
			for (int b = -1; b <= 1; b++) {
				long k = ((long) (gi + a) << 32) ^ ((gk + b) & 0xFFFFFFFFL);
				FoamMesh m = CACHE.get(k);
				Foam.Cell c = m != null ? m.cell : Foam.cell(seed, gi + a, gk + b);
				double dx = x - c.x, dy = y - c.y, dz = z - c.z;
				double d2 = dx * dx + dy * dy + dz * dz;
				double lo = c.r - 0.01, hi = c.r + Foam.SKIN + 0.01;
				if (d2 < lo * lo || d2 >= hi * hi) continue;
				if (m == null) { m = new FoamMesh(c); CACHE.put(k, m); }
				return m;
			}
		return null;
	}
}
