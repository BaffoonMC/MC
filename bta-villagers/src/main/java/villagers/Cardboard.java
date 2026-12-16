package villagers;

import net.minecraft.core.block.Block;
import net.minecraft.core.block.BlockLogic;
import net.minecraft.core.block.material.Materials;
import net.minecraft.core.item.Item;
import net.minecraft.core.world.Dimension;
import net.minecraft.core.world.biome.Biome;
import net.minecraft.core.world.type.WorldType;
import turniplabs.halplibe.helper.BlockBuilder;

/**
 * The Cardboard: islands of stacked boxes floating in a purple void, a few loose boxes drifting between them, and
 * card bridges with steps from one island to the next. You're posted there with a Packing Slip, and posted home
 * with it again.
 *
 * The terrain is worked out here, per column, from the world seed alone (no world needed), so the generator, the
 * landing and the tests all agree: islands sit on a jittered grid, each a heap of single boxes whose height changes in
 * steps every two blocks (so they climb like stairs), tapering away underneath.
 */
public final class Cardboard {
	private Cardboard() {}

	public static Block<BlockLogic> boxTan, boxLight, boxPink, boxLabel, plain;
	public static Item slip;
	/** The box portal: an open box with the swirl in it (BlockLogicBoxPortal). */
	public static Block<BlockLogicBoxPortal> boxPortal;
	public static Biome biome;
	public static WorldType type;
	public static Dimension dim;

	/** Registers the blocks, the slip, the biome, the world type and the dimension (after everything else, so no id moves). */
	static void register(String mod, int blockStart, int itemStart, java.util.function.IntUnaryOperator freeBlock, java.util.function.IntUnaryOperator freeItem) {
		int b = freeBlock.applyAsInt(blockStart);
		boxTan = box(mod, "cardboard_box", "cardboard_tan_side", b);
		boxLight = box(mod, "cardboard_box_light", "cardboard_light_side", b = freeBlock.applyAsInt(b + 1));
		boxPink = box(mod, "cardboard_box_pink", "cardboard_pink_side", b = freeBlock.applyAsInt(b + 1));
		boxLabel = box(mod, "cardboard_box_label", "cardboard_label_side", b = freeBlock.applyAsInt(b + 1));
		plain = box(mod, "cardboard", "cardboard_plain", b = freeBlock.applyAsInt(b + 1));
		slip = new ItemPackingSlip(mod + ".packing_slip", mod + ":item/packing_slip", freeItem.applyAsInt(itemStart));
		boxPortal = new BlockBuilder(mod).setHardness(0.5F).setResistance(0.5F).setFlammability(30, 60).setLuminance(9).setLightOpacity(0)
			.setBlockSound(net.minecraft.core.sound.BlockSounds.CLOTH)
			.build("box_portal", "box_portal_side", freeBlock.applyAsInt(plain.id() + 1), BlockLogicBoxPortal::new);
		biome = net.minecraft.core.world.biome.Biomes.register(mod + ":cardboard", new BiomeCardboard(mod + ".cardboard"));
		type = net.minecraft.core.world.type.WorldTypes.register(mod + ":cardboard", new WorldTypeCardboard("worldType." + mod + ".cardboard"));
		Dimension d = new Dimension(mod + ".cardboard", Dimension.OVERWORLD, 1.0F, null, type);
		for (int id = 3; id < 64; id++) {                             // the next free number (ids must stay contiguous)
			try { Dimension.registerDimension(id, d); d.id = id; dim = d; break; } catch (IllegalArgumentException taken) {}
		}
		System.out.println("[btavillagers] Cardboard: blocks " + boxTan.id() + ".." + plain.id() + ", box portal " + boxPortal.id() + ", slip " + slip.id + ", dimension " + (dim == null ? "NOT registered" : dim.id));
	}

	private static Block<BlockLogic> box(String mod, String name, String texture, int id) {
		Block<BlockLogic> blk = new BlockBuilder(mod).setHardness(0.5F).setResistance(0.5F).setFlammability(30, 60)
			.setBlockSound(net.minecraft.core.sound.BlockSounds.CLOTH)
			.build(name, texture, id, bl -> new BlockLogic(bl, Materials.CLOTH));
		return blk;
	}

	// ------------------------------------------------------------------------------------------------ the terrain
	static final int AIR = 0, TAN = 1, LIGHT = 2, PINK = 3, LABEL = 4, PLAIN = 5;
	static final int GRID = 36;

	private static long mix(long h) { h ^= h >>> 33; h *= 0xff51afd7ed558ccdL; h ^= h >>> 33; h *= 0xc4ceb9fe1a85ec53L; h ^= h >>> 33; return h; }
	static double rnd(long seed, long a, long b, long c, int salt) {
		return (mix(seed ^ mix(a * 0x9E3779B97F4A7C15L ^ mix(b * 0xC2B2AE3D27D4EB4FL ^ mix(c * 0x165667B19E3779F9L + salt)))) >>> 11) / (double) (1L << 53);
	}

	/** One island: where it is, how wide, how high its top sits and how deep its underside hangs. */
	static final class Island {
		final double cx, cz, r, phase; final int top, depth;
		Island(long seed, int i, int j) {
			if (i == 0 && j == 0) { cx = 8; cz = 8; r = 15; top = 80; depth = 12; phase = 0; return; }   // where you first arrive
			cx = i * GRID + 6 + rnd(seed, i, j, 0, 1) * 24; cz = j * GRID + 6 + rnd(seed, i, j, 0, 2) * 24;
			r = 8 + rnd(seed, i, j, 0, 3) * 9; top = 68 + (int) (rnd(seed, i, j, 0, 4) * 26); depth = 6 + (int) (rnd(seed, i, j, 0, 5) * 10);
			phase = rnd(seed, i, j, 0, 6) * 6.283;
		}
		static boolean exists(long seed, int i, int j) { return (i == 0 && j == 0) || rnd(seed, i, j, 0, 0) < 0.8; }
		/** 0 at its middle, 1 at its edge (wobbly), more outside. */
		double edge(double x, double z) {
			double dx = x - cx, dz = z - cz, a = Math.atan2(dz, dx);
			return Math.sqrt(dx * dx + dz * dz) / (r * (1.0 + 0.16 * Math.sin(a * 3 + phase) + 0.08 * Math.sin(a * 5 - phase)));
		}
	}

	/** The column at (x, z): fills col[y] with a material code (col.length > top). Returns the highest solid y, or -1. */
	static int column(long seed, int x, int z, int[] col) {
		java.util.Arrays.fill(col, AIR);
		int gi = Math.floorDiv(x, GRID), gj = Math.floorDiv(z, GRID), best = -1;
		int bx = Math.floorDiv(x, 2), bz = Math.floorDiv(z, 2);             // boxes stack in 2x2 columns: steps, not slopes
		for (int i = gi - 1; i <= gi + 1; i++)
			for (int j = gj - 1; j <= gj + 1; j++) {
				if (!Island.exists(seed, i, j)) continue;
				Island is = new Island(seed, i, j);
				double e = is.edge(bx * 2 + 1, bz * 2 + 1);
				if (e >= 1.0) continue;
				double rr = rnd(seed, bx, bz, 7, 8);                                // a rise to the middle, a box higher here and there,
				int top = is.top + (int) Math.round((1.0 - e) * 4.0) - 2 + (rr < 0.3 ? 1 : 0)
					+ (rr > 0.95 ? 2 + (int) (rnd(seed, bx, bz, 7, 15) * 2) : 0); // and the odd tall stack
				int under = is.top - (int) Math.round(is.depth * Math.sqrt(1.0 - e * e)) - (int) (rnd(seed, bx, bz, 7, 9) * 2.0);
				for (int y = Math.max(1, under); y <= top && y < col.length; y++) col[y] = boxAt(seed, x, y, z);
				best = Math.max(best, top);
				if (i == 0 && j == 0 && Math.abs(x - 8) <= 2 && Math.abs(z - 8) <= 2) {   // a flat card landing in the middle of the first
					for (int y = is.top + 3; y < col.length; y++) col[y] = AIR;
					col[is.top + 2] = PLAIN; best = is.top + 2;
				}
				// bridges, east and south, to the next island along if there is one (half of them)
				for (int k = 0; k < 2; k++) {
					int ni = i + (k == 0 ? 1 : 0), nj = j + (k == 1 ? 1 : 0);
					if (!Island.exists(seed, ni, nj) || rnd(seed, i, j, k, 10) > 0.6) continue;
					Island o = new Island(seed, ni, nj);
					double vx = o.cx - is.cx, vz = o.cz - is.cz, len2 = vx * vx + vz * vz;
					double t = ((x + 0.5 - is.cx) * vx + (z + 0.5 - is.cz) * vz) / len2;
					if (t < 0 || t > 1) continue;
					double px = is.cx + vx * t - (x + 0.5), pz = is.cz + vz * t - (z + 0.5);
					if (px * px + pz * pz > 1.6 * 1.6) continue;
					if (is.edge(x + 0.5, z + 0.5) < 0.85 || o.edge(x + 0.5, z + 0.5) < 0.85) continue;   // not over the islands
					int y = (int) Math.round(is.top + 2 + (o.top - is.top) * t);    // stepping up or down as it goes
					if (y > 0 && y < col.length && col[y] == AIR) { col[y] = PLAIN; best = Math.max(best, y); }
				}
			}
		// loose boxes, drifting in the void: one in about thirty 6x6x6 spaces
		int cx = Math.floorDiv(x, 6), cz = Math.floorDiv(z, 6);
		for (int cy = 6; cy < 23; cy++) {
			if (rnd(seed, cx, cy, cz, 11) > 0.035) continue;
			int px = (int) (rnd(seed, cx, cy, cz, 12) * 6), pz = (int) (rnd(seed, cx, cy, cz, 13) * 6), py = cy * 6 + (int) (rnd(seed, cx, cy, cz, 14) * 6);
			if (Math.floorMod(x, 6) == px && Math.floorMod(z, 6) == pz && py < col.length && col[py] == AIR) col[py] = boxAt(seed, x, py, z);
		}
		return best;
	}

	/** Which box a block is: mostly plain tan, some lighter, some pinker, the odd one labelled. */
	static int boxAt(long seed, int x, int y, int z) {
		double r = rnd(seed, x, y, z, 20);
		return r < 0.5 ? TAN : r < 0.75 ? LIGHT : r < 0.92 ? PINK : LABEL;
	}

	static int[] palette() {
		int[] p = new int[6];
		p[TAN] = boxTan.id(); p[LIGHT] = boxLight.id(); p[PINK] = boxPink.id(); p[LABEL] = boxLabel.id(); p[PLAIN] = plain.id();
		return p;
	}

	/** Somewhere to stand on arrival: the top of the island nearest the spot you left from (scaled in, like the Nether). */
	/** A box portal home, a couple of steps from where you landed (if there isn't one near already). */
	static void returnBox(net.minecraft.core.world.World w, double x, double y, double z) {
		if (boxPortal == null) return;
		int bx = net.minecraft.core.util.helper.MathHelper.floor(x), by = net.minecraft.core.util.helper.MathHelper.floor(y), bz = net.minecraft.core.util.helper.MathHelper.floor(z);
		for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) for (int dy = -2; dy <= 2; dy++)
			if (w.getBlockId(bx + dx, by + dy, bz + dz) == boxPortal.id()) return;
		int[][] tries = {{2, 0}, {0, 2}, {-2, 0}, {0, -2}, {2, 2}, {-2, -2}, {2, -2}, {-2, 2}};
		for (int[] t : tries) {
			int px = bx + t[0], pz = bz + t[1];
			if (w.getBlockId(px, by, pz) == 0 && w.getBlockId(px, by + 1, pz) == 0 && w.isBlockNormalCube(px, by - 1, pz)) {
				w.setBlockWithNotify(px, by, pz, boxPortal.id());
				return;
			}
		}
	}

	static double[] landing(long seed, double fromX, double fromZ) {
		int[] col = new int[160];
		int x0 = (int) Math.floor(fromX / 8.0), z0 = (int) Math.floor(fromZ / 8.0);
		for (int r = 0; r < 200; r += 2)
			for (int a = 0; a < Math.max(1, r * 3); a++) {
				double ang = a * 2 * Math.PI / Math.max(1, r * 3);
				int x = x0 + (int) Math.round(Math.cos(ang) * r), z = z0 + (int) Math.round(Math.sin(ang) * r);
				int top = column(seed, x, z, col);
				if (top > 0 && col[top] != AIR && (top + 1 >= col.length || col[top + 1] == AIR)) return new double[]{x + 0.5, top + 1, z + 0.5};
			}
		column(seed, 8, 8, col);
		return new double[]{8.5, 82 + 1, 8.5};
	}
}
