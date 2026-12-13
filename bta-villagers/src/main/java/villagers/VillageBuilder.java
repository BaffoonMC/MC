package villagers;

import java.util.Random;

/**
 * Builds the part of a village that lies in one chunk, as that chunk generates. It only ever touches blocks
 * inside that chunk, so a village never makes the game generate chunks further out: the centre well or meeting
 * point, a building, farm or pen (each fits inside its own chunk), the dirt-path streets that run along the chunk
 * edges around the centre, and the short paths from each door to the street. Works through a Site, so it knows
 * nothing of the game itself.
 */
public final class VillageBuilder {
	private VillageBuilder() {}

	/** What the builder needs from the world. */
	public interface Site {
		int WATER = Integer.MIN_VALUE;
		/** The y of the topmost ground block (grass, dirt, sand, stone...) at x, z, past trees and plants; WATER if water is on top. */
		int ground(int x, int z);
		/** Whether x, y, z is solid ground a building can stand on (not air, water, leaves or plants). */
		boolean solid(int x, int y, int z);
		/** Place a block: a Blocks field name ("AIR" for air) and its data value. */
		void place(int x, int y, int z, String field, int meta);
		/** A villager of this profession (Villagers.PROFESSIONS), or the Defendor when profession is -1. */
		void spawn(double x, double y, double z, int profession);
		/** Whether x, y, z is empty air. */
		default boolean air(int x, int y, int z) { return !solid(x, y, z); }
		// what an abandoned village holds instead of its people
		default void impale(double x, double y, double z, float yaw, int face, boolean mouth) {}
		default void corpse(double x, double y, double z, float yaw, int face, int rot) {}
		default void cultist(double x, double y, double z) {}
		default void bearer(double x, double y, double z) {}
		/** A dried blood stain on the ground at x, z (on top of whatever is there). */
		default void blood(int x, int z, int stain) {}
	}

	/**
	 * How a village is left once the cult is done with it: built as it was, then ruined as each block goes in -
	 * doors hanging open, windows smashed out, torches long burnt out, crops dead, holes in walls and roofs -
	 * and nobody living in it.
	 */
	static final class Ruin implements Site {
		private final Site s;
		private final Random r;
		Ruin(Site s, Random r) { this.s = s; this.r = r; }
		@Override public int ground(int x, int z) { return s.ground(x, z); }
		@Override public boolean solid(int x, int y, int z) { return s.solid(x, y, z); }
		@Override public boolean air(int x, int y, int z) { return s.air(x, y, z); }
		@Override public void spawn(double x, double y, double z, int profession) {}          // no one left
		@Override public void place(int x, int y, int z, String f, int meta) {
			if (f.startsWith("DOOR_") && !f.contains("TRAP")) meta |= 4;                     // left open (both halves alike)
			else if (f.contains("GLASS") && r.nextInt(100) < 45) f = "AIR";                 // smashed
			else if (f.startsWith("TORCH") && r.nextInt(100) < 80) f = "AIR";              // burnt out
			else if (f.startsWith("CROPS")) { if (r.nextInt(100) < 55) f = "AIR"; else meta = r.nextInt(3); }
			else if (f.startsWith("FARMLAND") && r.nextInt(100) < 60) { f = "DIRT"; meta = 0; }
			else if ((f.startsWith("FLOWER") || f.equals("TALLGRASS")) && r.nextInt(2) == 0) f = "AIR";
			else if ((f.startsWith("PLANKS") || f.startsWith("LOG") || f.startsWith("COBBLE") || f.startsWith("STAIRS_PLANKS")) && r.nextInt(100) < 3) f = "AIR";   // holes
			s.place(x, y, z, f, meta);
		}
		@Override public void impale(double x, double y, double z, float yaw, int face, boolean mouth) { s.impale(x, y, z, yaw, face, mouth); }
		@Override public void corpse(double x, double y, double z, float yaw, int face, int rot) { s.corpse(x, y, z, yaw, face, rot); }
		@Override public void cultist(double x, double y, double z) { s.cultist(x, y, z); }
		@Override public void bearer(double x, double y, double z) { s.bearer(x, y, z); }
		@Override public void blood(int x, int z, int stain) { s.blood(x, z, stain); }
	}

	// data values, in BTA's own terms, indexed by direction 0 north, 1 east, 2 south, 3 west
	private static final int[] STAIRS = {2, 1, 3, 0};      // which way the low step faces
	private static final int[] DOOR = {0, 1, 2, 3};        // which edge of its block the door panel sits on
	private static final int[] WALL_TORCH = {3, 2, 4, 1};  // which side the wall it hangs on is
	private static final int[] LADDER = {2, 5, 3, 4};      // which way it faces
	private static final int[] BED = {2, 3, 0, 1};         // foot to head
	private static final int[] CHEST = {0, 1, 2, 3};       // front
	private static final int[] FURNACE = {2, 5, 3, 4};     // front
	private static final int[] GATE = {0, 1, 2, 3};        // facing
	private static final int[] TRAPDOOR = {1, 2, 0, 3};    // facing
	private static final int[] DX = {0, 1, 0, -1}, DZ = {-1, 0, 1, 0};

	public static void buildChunk(VillagePlan plan, int chunkX, int chunkZ, Site real) {
		int x0 = chunkX * 16, z0 = chunkZ * 16;
		Random rnd = new Random(plan.seed ^ (chunkX * 73428767L + chunkZ * 912931L));
		Site site = plan.abandoned ? new Ruin(real, new Random(rnd.nextLong())) : real;
		int wx0 = plan.chunkX * 16, wz0 = plan.chunkZ * 16;

		if (chunkX == plan.chunkX && chunkZ == plan.chunkZ) {
			VillagePieces.Piece c = plan.centre;
			int base = placePiece(c, 0, x0, z0, site, rnd);
			int lo = 8 - c.width / 2, hi = lo + c.width - 1;
			for (int i = 0; i < 16; i++) {                   // paths from the centre out to the four streets
				if (i < lo || i > hi) { path(site, x0 + i, z0 + 8); path(site, x0 + 8, z0 + i); }
			}
			if (c.width <= 6 && !VillagePieces.LAMPS.isEmpty()) {   // lamp posts by a small well
				placePieceAt(VillagePieces.LAMPS.get(0), 0, x0 + 3, z0 + 3, site, rnd);
				placePieceAt(VillagePieces.LAMPS.get(0), 0, x0 + 12, z0 + 12, site, rnd);
			}
			if (base != Site.WATER && plan.abandoned) {      // the square: stakes at the corners, the dead, those who did it
				int off = Math.min(7, Math.max(5, c.width / 2 + 1));             // just outside the well or square, however big
				int[][] corner = {{-off, -off}, {off, -off}, {off, off}, {-off, off}};
				for (int k = 0; k < 4; k++) {
					int sx = x0 + 8 + corner[k][0], sz = z0 + 8 + corner[k][1];
					stake(site, sx, sz, facing(corner[k][0], corner[k][1]), rnd);
				}
				for (int k = 0; k < 2 + rnd.nextInt(2); k++) body(site, x0 + 2 + rnd.nextInt(12), z0 + 2 + rnd.nextInt(12), rnd);
				for (int k = 0; k < 14; k++) site.blood(x0 + 1 + rnd.nextInt(14), z0 + 1 + rnd.nextInt(14), rnd.nextInt(4));
				int cy = site.ground(x0 + 8, z0 + 2);
				if (cy != Site.WATER) {
					site.cultist(x0 + 6.5, cy + 1, z0 + 2.5);
					site.cultist(x0 + 10.5, cy + 1, z0 + 3.5);
					if (rnd.nextInt(3) == 0) site.bearer(x0 + 8.5, cy + 1, z0 + 13.5);
				}
			} else if (base != Site.WATER) {                 // the Defendor keeps watch by the centre
				int dz = Math.min(15, hi + 2);
				int y = site.ground(x0 + 8, z0 + dz);
				if (y != Site.WATER) site.spawn(x0 + 9.5, y + 1, z0 + dz + 0.5, -1);
			}
		}

		for (VillagePlan.Plot p : plan.plots) {
			if (plan.chunkX + p.ox != chunkX || plan.chunkZ + p.oz != chunkZ) continue;
			int base = placePiece(p.piece, p.facing, x0, z0, site, rnd);
			if (base == Site.WATER) continue;
			if (p.piece.doorX >= 0) {                        // a path from in front of the door out to the street
				int[] start = toWorld(p.piece, p.facing, x0 + 8 - footW(p.piece, p.facing) / 2, z0 + 8 - footD(p.piece, p.facing) / 2, p.piece.doorX, -1);
				int x = start[0], z = start[1], ex = x, ez = z;
				for (int n = 0; n < 16; n++, x += DX[p.facing], z += DZ[p.facing]) {
					if (x < x0 || x >= x0 + 16 || z < z0 || z >= z0 + 16) break;
					path(site, x, z);
					ex = x; ez = z;
					if (plan.abandoned && rnd.nextInt(3) == 0) site.blood(x, z, rnd.nextInt(4));
					if (p.facing % 2 == 1 ? (x == wx0 - 1 || x == wx0 + 16) : (z == wz0 - 1 || z == wz0 + 16)) break;
				}
				if (plan.abandoned) {
					// a body on the doorstep; a stake beside the path where it meets the street, facing the house
					body(site, start[0], start[1], rnd);
					int side = rnd.nextBoolean() ? 1 : -1;
					int sx = ex + DZ[p.facing] * 2 * side, sz = ez - DX[p.facing] * 2 * side;   // two blocks to one side of the path
					if (sx >= x0 && sx < x0 + 16 && sz >= z0 && sz < z0 + 16) stake(site, sx, sz, (p.facing + 2) % 4, rnd);
				}
			}
			int ox = x0 + 8 - footW(p.piece, p.facing) / 2, oz = z0 + 8 - footD(p.piece, p.facing) / 2;
			for (VillagePieces.Spawn s : p.piece.spawns) {
				int[] w = toWorld(p.piece, p.facing, ox, oz, s.x, s.z);
				int prof = s.profession >= 0 ? s.profession : rnd.nextInt(5);
				site.spawn(w[0] + 0.5, base + s.y + 0.6, w[1] + 0.5, prof);
			}
		}

		// the streets: dirt path along the chunk edges around the centre chunk, a "#" through the village
		for (int x = x0; x < x0 + 16; x++)
			for (int z = z0; z < z0 + 16; z++) {
				boolean alongZ = (x == wx0 - 1 || x == wx0 + 16) && z >= wz0 - 16 && z < wz0 + 32;
				boolean alongX = (z == wz0 - 1 || z == wz0 + 16) && x >= wx0 - 16 && x < wx0 + 32;
				if (alongZ || alongX) path(site, x, z);
			}
		if (plan.abandoned) {
			// now and then a stake beside the street, a step off it, facing the road
			for (int x = x0; x < x0 + 16; x++)
				for (int z = z0; z < z0 + 16; z++) {
					boolean alongZ = (x == wx0 - 1 || x == wx0 + 16) && z >= wz0 - 16 && z < wz0 + 32;
					boolean alongX = (z == wz0 - 1 || z == wz0 + 16) && x >= wx0 - 16 && x < wx0 + 32;
					if (!(alongZ ^ alongX) || ((alongZ ? z : x) & 7) != 3 || rnd.nextInt(100) >= 25) continue;
					int out = alongZ ? (x == wx0 - 1 ? -2 : 2) : (z == wz0 - 1 ? -2 : 2);
					int sx = alongZ ? x + out : x, sz = alongZ ? z : z + out;
					if (sx < x0 || sx >= x0 + 16 || sz < z0 || sz >= z0 + 16) continue;
					stake(site, sx, sz, alongZ ? (out < 0 ? 1 : 3) : (out < 0 ? 2 : 0), rnd);
				}
			// cobwebs under the ceilings
			for (int x = x0; x < x0 + 16; x++)
				for (int z = z0; z < z0 + 16; z++) {
					int g = site.ground(x, z);
					if (g == Site.WATER) continue;
					for (int y = g + 2; y < g + 12; y++)
						if (site.air(x, y, z) && site.solid(x, y + 1, z) && rnd.nextInt(100) < 7) { real.place(x, y, z, "COBWEB", 0); break; }
				}
		}
	}

	/** A yaw (degrees, the game's: 0 south, 90 west) facing direction d (0 N, 1 E, 2 S, 3 W). */
	private static float yaw(int d) { return new float[]{180F, 270F, 0F, 90F}[d & 3]; }

	/** The direction pointing away from the centre, for a corner offset. */
	private static int facing(int dx, int dz) { return Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? 1 : 3) : (dz > 0 ? 2 : 0); }

	/** A villager on a stake at x, z, facing d; a stain at its foot. */
	private static void stake(Site site, int x, int z, int d, Random rnd) {
		int y = site.ground(x, z);
		if (y == Site.WATER || !site.air(x, y + 1, z) || !site.air(x, y + 2, z)) return;
		site.impale(x + 0.5, y + 1, z + 0.5, yaw(d) + rnd.nextInt(21) - 10, rnd.nextInt(5), rnd.nextInt(3) == 0);
		site.blood(x, z, rnd.nextInt(4));
	}

	/** A body lying at x, z, some days dead. */
	private static void body(Site site, int x, int z, Random rnd) {
		int y = site.ground(x, z);
		if (y == Site.WATER || !site.air(x, y + 1, z)) return;
		site.corpse(x + 0.5, y + 1, z + 0.5, rnd.nextInt(360), rnd.nextInt(5), rnd.nextInt(3));
		site.blood(x, z, rnd.nextInt(4));
	}

	/** Footprint size along x and z once turned to face this way. */
	private static int footW(VillagePieces.Piece p, int facing) { return facing % 2 == 0 ? p.width : p.depth; }
	private static int footD(VillagePieces.Piece p, int facing) { return facing % 2 == 0 ? p.depth : p.width; }

	/** Piece coordinates (column x, row z, front row 0) to world x, z, for a piece with its corner at ox, oz whose front faces `facing`. */
	static int[] toWorld(VillagePieces.Piece p, int facing, int ox, int oz, int lx, int lz) {
		switch (facing) {
			case 1: return new int[]{ox + p.depth - 1 - lz, oz + lx};
			case 2: return new int[]{ox + p.width - 1 - lx, oz + p.depth - 1 - lz};
			case 3: return new int[]{ox + lz, oz + p.width - 1 - lx};
			default: return new int[]{ox + lx, oz + lz};
		}
	}

	/** Builds a piece centred in its chunk. Returns the ground height it stands on, or WATER if it would have stood in water. */
	static int placePiece(VillagePieces.Piece p, int facing, int x0, int z0, Site site, Random rnd) {
		return placePieceAt(p, facing, x0 + 8, z0 + 8, site, rnd);
	}

	/** Builds a piece centred on cx, cz, at the ground height under its middle. */
	static int placePieceAt(VillagePieces.Piece p, int facing, int cx, int cz, Site site, Random rnd) {
		int ox = cx - footW(p, facing) / 2, oz = cz - footD(p, facing) / 2;
		int[] mid = toWorld(p, facing, ox, oz, p.width / 2, p.depth / 2);
		int base = site.ground(mid[0], mid[1]);
		if (base == Site.WATER) return Site.WATER;
		int top = base + p.height + 2;
		for (int lz = 0; lz < p.depth; lz++)
			for (int lx = 0; lx < p.width; lx++) {
				int[] w = toWorld(p, facing, ox, oz, lx, lz);
				for (int y = base + 1; y <= top; y++) site.place(w[0], y, w[1], "AIR", 0);       // clear the ground
				if (p.layers[0][lz][lx] != '.')                                                     // and shore it up
					for (int y = base - 1; y > base - 10 && !site.solid(w[0], y, w[1]); y--) site.place(w[0], y, w[1], "DIRT", 0);
			}
		for (int ly = 0; ly < p.height; ly++)
			for (int lz = 0; lz < p.depth; lz++)
				for (int lx = 0; lx < p.width; lx++) {
					char c = p.layers[ly][lz][lx];
					if (c == '.') continue;
					VillagePieces.Spec s = p.palette.get(c);
					int[] w = toWorld(p, facing, ox, oz, lx, lz);
					site.place(w[0], base + ly, w[1], s.field, meta(s, facing));
				}
		return base;
	}

	/** A block's data value once the piece is turned to face `facing`. */
	static int meta(VillagePieces.Spec s, int facing) {
		int d = s.dir < 0 ? 0 : (s.dir + facing) % 4;
		switch (s.mode) {
			case "stairs": return STAIRS[d] | s.flags;
			case "door": return DOOR[d] | s.flags;
			case "wtorch": return WALL_TORCH[d];
			case "ladder": return LADDER[d];
			case "bed": return BED[d] | s.flags;
			case "chest": return CHEST[d];
			case "furnace": return FURNACE[d];
			case "gate": return GATE[d] | s.flags;
			case "trap": return TRAPDOOR[d] | s.flags;
			case "log": return s.meta == 0 || facing % 2 == 0 ? s.meta : 3 - s.meta;   // x and z swap when turned a quarter
			default: return s.meta;
		}
	}

	private static void path(Site site, int x, int z) {
		int y = site.ground(x, z);
		if (y == Site.WATER) return;
		site.place(x, y, z, "PATH_DIRT", 0);
		site.place(x, y + 1, z, "AIR", 0);                     // no grass or flowers growing out of the path
	}
}
