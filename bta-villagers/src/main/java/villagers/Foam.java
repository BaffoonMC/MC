package villagers;

/**
 * The shape of the Foam - the Sphere's own dimension. Pure arithmetic, no game classes, so the same
 * numbers serve the chunk generator, the arrival code and the tests.
 *
 * The Foam is a solid mass of flesh blown full of round rooms:
 *  - CELLS: one great hollow sphere per 112-block grid square (radius 30-44), each with a small sun
 *    hung at its exact centre, a level floor in the bottom of the bowl, and a lining that depends on
 *    the cell's kind (flesh, bone, eyes, stars);
 *  - TUNNELS: round bores joining every cell to its four neighbours, entering at floor height;
 *  - BUBBLES: small sealed spheres scattered through the mass, found only by digging (or cut open
 *    where a tunnel or cell happens to cross one);
 *  - ORBS: ore grows here as balls, never veins.
 * The inside of every cell is a true sphere: its innermost blocks draw a smooth curved skin
 * ({@link FoamMesh}) instead of cubes, and the Foam's own blocks are drawn as balls.
 * Nothing in it has a corner.
 */
public final class Foam {
	private Foam() {}

	public static final int GRID = 112;
	public static final int TOP = 255;

	/** Material codes the generator turns into blocks. */
	public static final int AIR = 0, FLESH = 1, BONE = 2, LINE_FLESH = 3, LINE_BONE = 4, LINE_EYE = 5, EYE = 6,
		LINE_STAR = 7, STAR = 8, LUMEN = 9, FLOOR_FLESH = 10, FLOOR_BONE = 11, FLOOR_EYE = 12, FLOOR_STAR = 13,
		BEDROCK = 14, ORE_COAL = 15, ORE_IRON = 16, ORE_GOLD = 17, ORE_REDSTONE = 18, ORE_LAPIS = 19, ORE_DIAMOND = 20,
		SKIN_FLESH = 21, SKIN_BONE = 22, SKIN_NIGHT = 23;

	/** The smooth skin of a cell is this many blocks thick, measured outward from the cell's radius. */
	public static final double SKIN = 1.8;

	/** One great cell: centre, radius, kind (0 flesh, 1 bone, 2 eyes, 3 stars). */
	public static final class Cell {
		public final int x, y, z, r, kind;
		Cell(int x, int y, int z, int r, int kind) { this.x = x; this.y = y; this.z = z; this.r = r; this.kind = kind; }
		/** Height of the level floor's top surface (the first air block above it). */
		public int floorY() { return (int) Math.ceil(y - 0.80 * r); }
		/** Where the tunnels leave from: on the centre line, a little above the floor. */
		double mouthY() { return y - 0.72 * r; }
	}

	public static long mix(long seed, long a, long b, long c) {
		long h = seed ^ 0x9E3779B97F4A7C15L;
		h = (h ^ a) * 0xBF58476D1CE4E5B9L; h ^= h >>> 29;
		h = (h ^ b) * 0x94D049BB133111EBL; h ^= h >>> 31;
		h = (h ^ c) * 0xD6E8FEB86659FD93L; h ^= h >>> 32;
		return h;
	}

	private static int range(long h, int shift, int n) { return (int) (((h >>> shift) & 0xFFFF) % n); }

	/** The cell that owns grid square (i, k). Its centre is snapped to the middle of a chunk so the sun
	 *  hung there never straddles a chunk border. */
	public static Cell cell(long seed, int i, int k) {
		long h = mix(seed, i, k, 11);
		int x = i * GRID + GRID / 2 + range(h, 0, 21) - 10;
		int z = k * GRID + GRID / 2 + range(h, 16, 21) - 10;
		x = (x & ~15) + 8;
		z = (z & ~15) + 8;
		int r = 30 + range(h, 32, 15);
		int y = 104 + range(h, 48, 41) - 20;
		int kind = (int) ((mix(seed, i, k, 23) >>> 20) & 3);
		return new Cell(x, y, z, r, kind);
	}

	/** The cell whose grid square contains (x, z) - where a traveller arrives. */
	public static Cell cellAt(long seed, int x, int z) {
		return cell(seed, Math.floorDiv(x, GRID), Math.floorDiv(z, GRID));
	}

	static final double TUNNEL_R = 3.3;

	/** Squared distance from a point to the segment a-b. */
	static double segDist2(double px, double py, double pz, double ax, double ay, double az, double bx, double by, double bz) {
		double dx = bx - ax, dy = by - ay, dz = bz - az;
		double t = ((px - ax) * dx + (py - ay) * dy + (pz - az) * dz) / (dx * dx + dy * dy + dz * dz);
		t = t < 0 ? 0 : t > 1 ? 1 : t;
		double qx = ax + dx * t - px, qy = ay + dy * t - py, qz = az + dz * t - pz;
		return qx * qx + qy * qy + qz * qz;
	}

	/** Smooth-ish 3D value noise in 0..1, period-free, cheap. */
	static double noise(long seed, double x, double y, double z) {
		int x0 = (int) Math.floor(x), y0 = (int) Math.floor(y), z0 = (int) Math.floor(z);
		double fx = x - x0, fy = y - y0, fz = z - z0;
		fx = fx * fx * (3 - 2 * fx); fy = fy * fy * (3 - 2 * fy); fz = fz * fz * (3 - 2 * fz);
		double v = 0;
		for (int c = 0; c < 8; c++) {
			int ox = c & 1, oy = (c >> 1) & 1, oz = (c >> 2) & 1;
			double w = (ox == 1 ? fx : 1 - fx) * (oy == 1 ? fy : 1 - fy) * (oz == 1 ? fz : 1 - fz);
			v += w * ((mix(seed, x0 + ox, y0 + oy, z0 + oz) >>> 40) / (double) (1 << 24));
		}
		return v;
	}

	/** Everything a 16x16 column of the world needs, gathered once per chunk. */
	public static final class Region {
		final long seed;
		final Cell[] cells;        // the 5x5 block of cells around the chunk
		final double[][] tunnels;  // {ax, ay, az, bx, by, bz} for the tunnels that can reach this chunk
		final int[][] bubbles;     // {x, y, z, r}
		final int[][] orbs;        // {x, y, z, r*10, material}

		public Region(long seed, int chunkX, int chunkZ) {
			this.seed = seed;
			int x0 = chunkX << 4, z0 = chunkZ << 4;
			int gi = Math.floorDiv(x0 + 8, GRID), gk = Math.floorDiv(z0 + 8, GRID);
			Cell[][] grid = new Cell[5][5];
			java.util.List<Cell> near = new java.util.ArrayList<>();
			for (int a = 0; a < 5; a++) for (int b = 0; b < 5; b++) {
				Cell c = grid[a][b] = cell(seed, gi + a - 2, gk + b - 2);
				if (c.x + c.r + 5 >= x0 && c.x - c.r - 5 <= x0 + 15 && c.z + c.r + 5 >= z0 && c.z - c.r - 5 <= z0 + 15) near.add(c);
			}
			cells = near.toArray(new Cell[0]);
			java.util.List<double[]> tl = new java.util.ArrayList<>();
			for (int a = 0; a < 5; a++) for (int b = 0; b < 5; b++) {
				Cell c = grid[a][b];
				if (a < 4) addTunnel(tl, c, grid[a + 1][b], x0, z0);
				if (b < 4) addTunnel(tl, c, grid[a][b + 1], x0, z0);
			}
			tunnels = tl.toArray(new double[0][]);
			// bubbles: one candidate per 40-block cube
			java.util.List<int[]> bl = new java.util.ArrayList<>();
			for (int bi = Math.floorDiv(x0 - 12, 40); bi <= Math.floorDiv(x0 + 27, 40); bi++)
				for (int bk = Math.floorDiv(z0 - 12, 40); bk <= Math.floorDiv(z0 + 27, 40); bk++)
					for (int bj = 0; bj < 7; bj++) {
						long h = mix(seed, bi * 7919L + bj, bk, 37);
						if (range(h, 0, 100) >= 55) continue;
						int r = 5 + range(h, 16, 7);
						int bx = bi * 40 + range(h, 32, 40), bz = bk * 40 + range(h, 48, 40);
						int by = bj * 40 + (int) ((mix(seed, bi, bj * 31L + bk, 41) >>> 16) % 40);
						if (by - r < 4 || by + r > TOP - 4) continue;
						if (bx + r < x0 || bx - r > x0 + 15 || bz + r < z0 || bz - r > z0 + 15) continue;
						bl.add(new int[]{bx, by, bz, r});
					}
			bubbles = bl.toArray(new int[0][]);
			// ore orbs: one candidate per 20-block cube
			java.util.List<int[]> ol = new java.util.ArrayList<>();
			for (int oi = Math.floorDiv(x0 - 4, 20); oi <= Math.floorDiv(x0 + 19, 20); oi++)
				for (int ok = Math.floorDiv(z0 - 4, 20); ok <= Math.floorDiv(z0 + 19, 20); ok++)
					for (int oj = 0; oj < 13; oj++) {
						long h = mix(seed, oi * 104729L + oj, ok, 53);
						if (range(h, 0, 100) >= 60) continue;
						int roll = range(h, 16, 100);
						int mat = roll < 38 ? ORE_COAL : roll < 66 ? ORE_IRON : roll < 78 ? ORE_REDSTONE : roll < 88 ? ORE_GOLD : roll < 95 ? ORE_LAPIS : ORE_DIAMOND;
						int r10 = mat == ORE_DIAMOND ? 15 : 17 + range(h, 32, 10);
						int ox = oi * 20 + 2 + range(h, 48, 16), oz = ok * 20 + 2 + (int) ((mix(seed, oi, oj, ok * 3L + 59) >>> 8) % 16);
						int oy = oj * 20 + 2 + (int) ((mix(seed, oi, oj, ok * 5L + 61) >>> 8) % 16);
						if (oy < 5 || oy > TOP - 5) continue;
						if (ox + 3 < x0 || ox - 3 > x0 + 15 || oz + 3 < z0 || oz - 3 > z0 + 15) continue;
						ol.add(new int[]{ox, oy, oz, r10, mat});
					}
			orbs = ol.toArray(new int[0][]);
		}

		private static void addTunnel(java.util.List<double[]> out, Cell a, Cell b, int x0, int z0) {
			double pad = TUNNEL_R + 1;
			if (Math.max(a.x, b.x) + pad < x0 || Math.min(a.x, b.x) - pad > x0 + 15) return;
			if (Math.max(a.z, b.z) + pad < z0 || Math.min(a.z, b.z) - pad > z0 + 15) return;
			out.add(new double[]{a.x + 0.5, a.mouthY(), a.z + 0.5, b.x + 0.5, b.mouthY(), b.z + 0.5});
		}

		/** What is at world block (x, y, z). */
		public int at(int x, int y, int z) {
			if (y <= 0 || y >= TOP) return BEDROCK;
			double px = x + 0.5, py = y + 0.5, pz = z + 0.5;
			// inside a great cell?
			Cell lining = null;
			double liningDepth = 0;
			for (Cell c : cells) {
				double dx = px - (c.x + 0.5), dy = py - (c.y + 0.5), dz = pz - (c.z + 0.5);
				double d2 = dx * dx + dy * dy + dz * dz;
				double ro = c.r + 4.0;
				if (d2 >= ro * ro) continue;
				double d = Math.sqrt(d2);
				if (d < c.r) {
					if (d < 2.6) return LUMEN;                       // the sun at the centre
					if (y < c.floorY()) {                            // the level floor in the bowl
						if (inTunnel(px, py, pz)) return AIR;
						return FLOOR_FLESH + c.kind;
					}
					if (d >= c.r - 1.0 && !inTunnel(px, py, pz)) {   // things growing out of the skin
						int roll = (int) ((mix(seed, x, y, z * 7L + 3) >>> 12) % 1000);
						if (roll < 6) return LUMEN;
						if (c.kind == 2 && roll < 40) return EYE;
						if (c.kind == 3 && roll < 34) return STAR;
					}
					return AIR;
				}
				lining = c;
				liningDepth = d - c.r;
			}
			if (inTunnel(px, py, pz)) return AIR;
			for (int[] b : bubbles) {
				double dx = px - (b[0] + 0.5), dy = py - (b[1] + 0.5), dz = pz - (b[2] + 0.5);
				if (dx * dx + dy * dy + dz * dz < b[3] * (double) b[3]) return AIR;
			}
			if (lining != null) {
				if (liningDepth < SKIN) return lining.kind == 1 ? SKIN_BONE : lining.kind == 3 ? SKIN_NIGHT : SKIN_FLESH;
				return lining.kind == 3 ? LINE_STAR : LINE_FLESH;
			}
			for (int[] o : orbs) {
				double dx = px - (o[0] + 0.5), dy = py - (o[1] + 0.5), dz = pz - (o[2] + 0.5);
				if (dx * dx + dy * dy + dz * dz < o[3] * o[3] / 100.0) return o[4];
			}
			// the mass itself: flesh, shot through with seams of bone
			double n = noise(seed, x / 19.0, y / 9.0, z / 19.0);
			return n > 0.70 ? BONE : FLESH;
		}

		private boolean inTunnel(double px, double py, double pz) {
			for (double[] t : tunnels)
				if (segDist2(px, py, pz, t[0], t[1], t[2], t[3], t[4], t[5]) < TUNNEL_R * TUNNEL_R) return true;
			return false;
		}
	}
}
