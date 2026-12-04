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

	public static void buildChunk(VillagePlan plan, int chunkX, int chunkZ, Site site) {
		int x0 = chunkX * 16, z0 = chunkZ * 16;
		Random rnd = new Random(plan.seed ^ (chunkX * 73428767L + chunkZ * 912931L));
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
			if (base != Site.WATER) {                        // the Defendor keeps watch by the centre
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
				int x = start[0], z = start[1];
				for (int n = 0; n < 16; n++, x += DX[p.facing], z += DZ[p.facing]) {
					if (x < x0 || x >= x0 + 16 || z < z0 || z >= z0 + 16) break;
					path(site, x, z);
					if (p.facing % 2 == 1 ? (x == wx0 - 1 || x == wx0 + 16) : (z == wz0 - 1 || z == wz0 + 16)) break;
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
