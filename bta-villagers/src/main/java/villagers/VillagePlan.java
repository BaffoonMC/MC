package villagers;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Where villages are and what is in them, worked out from the world seed alone (no terrain needed), so every
 * chunk of a village agrees on the plan as it generates, and /locate village can find villages nobody has seen.
 *
 * The world is cut into regions of 64 x 64 chunks (1024 blocks); each region holds at most one village, in a
 * spot picked from the seed, if the biome there suits one. A village is a well or meeting point in its centre
 * chunk and up to eight plots in the chunks around it: 1-6 houses and workplaces facing the centre, a farm or
 * two, and sometimes an animal pen or garden. About a third of villages are found abandoned (see VillageBuilder).
 */
public final class VillagePlan {
	public static final int REGION = 64;                 // chunks
	private static final int MARGIN = 12;                // keeps a village inside its region

	public interface BiomeCheck { boolean suits(int blockX, int blockZ); }

	public static final class Plot {
		public final VillagePieces.Piece piece;
		public final int ox, oz;                         // chunk offset from the centre chunk
		public final int facing;                         // 0 north, 1 east, 2 south, 3 west: the way its front faces

		Plot(VillagePieces.Piece piece, int ox, int oz, int facing) {
			this.piece = piece; this.ox = ox; this.oz = oz; this.facing = facing;
		}
	}

	public final int chunkX, chunkZ;                     // the centre chunk
	public final long seed;
	public final VillagePieces.Piece centre;
	public final List<Plot> plots;
	/** Emptied by the cult: the same village, left to ruin, its people dead in the street or on stakes. */
	public final boolean abandoned;
	public static final int ABANDONED_PERCENT = 35;

	private VillagePlan(int chunkX, int chunkZ, long seed, VillagePieces.Piece centre, List<Plot> plots) {
		this.chunkX = chunkX; this.chunkZ = chunkZ; this.seed = seed; this.centre = centre; this.plots = plots;
		// its own draw, so deciding this moves nothing else about the village
		this.abandoned = new Random(seed ^ 0xA8A9D0EDC0FFEEL).nextInt(100) < ABANDONED_PERCENT;
	}

	public int centerX() { return chunkX * 16 + 8; }
	public int centerZ() { return chunkZ * 16 + 8; }

	public static int regionOf(int chunk) { return Math.floorDiv(chunk, REGION); }

	/** The village in region (rx, rz), or null if there is none. */
	public static VillagePlan of(long worldSeed, int rx, int rz, BiomeCheck biomes) {
		if (VillagePieces.CENTRES.isEmpty() || VillagePieces.HOMES.isEmpty()) return null;
		Random r = new Random(worldSeed * 0x9E3779B97F4A7C15L ^ (rx * 341873128712L + rz * 132897987541L) ^ 0x5EEDF00DL);
		for (int attempt = 0; attempt < 4; attempt++) {
			int cx = rx * REGION + MARGIN + r.nextInt(REGION - 2 * MARGIN);
			int cz = rz * REGION + MARGIN + r.nextInt(REGION - 2 * MARGIN);
			if (biomes.suits(cx * 16 + 8, cz * 16 + 8)) return build(cx, cz, r.nextLong());
		}
		return null;
	}

	private static VillagePlan build(int cx, int cz, long seed) {
		Random r = new Random(seed);
		VillagePieces.Piece centre = VillagePieces.CENTRES.get(r.nextInt(VillagePieces.CENTRES.size()));
		int homes = 1 + r.nextInt(6);
		int farms = VillagePieces.FARMS.isEmpty() ? 0 : homes >= 3 ? 1 + r.nextInt(2) : r.nextInt(2);
		List<int[]> slots = new ArrayList<>();
		for (int ox = -1; ox <= 1; ox++) for (int oz = -1; oz <= 1; oz++) if (ox != 0 || oz != 0) slots.add(new int[]{ox, oz});
		Collections.shuffle(slots, r);
		List<VillagePieces.Piece> houses = new ArrayList<>(VillagePieces.HOMES);
		Collections.shuffle(houses, r);                  // every house in a village is a different one
		List<Plot> plots = new ArrayList<>();
		int s = 0;
		for (int i = 0; i < homes && i < houses.size(); i++, s++)
			plots.add(new Plot(houses.get(i), slots.get(s)[0], slots.get(s)[1], facingToCentre(slots.get(s)[0], slots.get(s)[1], r)));
		for (int i = 0; i < farms && s < slots.size(); i++, s++)
			plots.add(new Plot(VillagePieces.FARMS.get(r.nextInt(VillagePieces.FARMS.size())), slots.get(s)[0], slots.get(s)[1], facingToCentre(slots.get(s)[0], slots.get(s)[1], r)));
		if (s < slots.size() && !VillagePieces.DECOR.isEmpty() && r.nextBoolean())
			plots.add(new Plot(VillagePieces.DECOR.get(r.nextInt(VillagePieces.DECOR.size())), slots.get(s)[0], slots.get(s)[1], facingToCentre(slots.get(s)[0], slots.get(s)[1], r)));
		return new VillagePlan(cx, cz, seed, centre, plots);
	}

	/** A plot's front faces the centre: along x if it sits east or west of it, along z if north or south (corners pick). */
	private static int facingToCentre(int ox, int oz, Random r) {
		boolean alongX = oz == 0 || (ox != 0 && r.nextBoolean());
		if (alongX) return ox > 0 ? 3 : 1;
		return oz > 0 ? 0 : 2;
	}

	/** The nearest village to a block position, searching outward region by region (up to maxRegions away). */
	public static VillagePlan nearest(long worldSeed, int blockX, int blockZ, int maxRegions, BiomeCheck biomes) {
		return nearest(worldSeed, blockX, blockZ, maxRegions, biomes, false);
	}

	/** As above; with abandonedOnly, only villages the cult has emptied. */
	public static VillagePlan nearest(long worldSeed, int blockX, int blockZ, int maxRegions, BiomeCheck biomes, boolean abandonedOnly) {
		int rx0 = regionOf(blockX >> 4), rz0 = regionOf(blockZ >> 4);
		VillagePlan best = null;
		long bestD = Long.MAX_VALUE;
		for (int ring = 0; ring <= maxRegions; ring++) {
			long reach = (long) Math.max(0, ring - 1) * REGION * 16;
			if (best != null && reach * reach > bestD) break;
			for (int dx = -ring; dx <= ring; dx++)
				for (int dz = -ring; dz <= ring; dz++) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) continue;
					VillagePlan p = of(worldSeed, rx0 + dx, rz0 + dz, biomes);
					if (p == null || abandonedOnly && !p.abandoned) continue;
					long ddx = p.centerX() - blockX, ddz = p.centerZ() - blockZ, d = ddx * ddx + ddz * ddz;
					if (d < bestD) { bestD = d; best = p; }
				}
		}
		return best;
	}
}
