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
	/** The big boxes' walls in three cards, packing tape, the two printed marks, and packing peanuts (registerMore). */
	public static Block<BlockLogic> cardTan, cardKraft, cardWhite, tape, printUp, printFragile, peanuts;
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

	/** The blocks the big boxes are built of: registered after everything else in the mod, so no id moves. */
	static void registerMore(String mod, int blockStart, java.util.function.IntUnaryOperator freeBlock) {
		int b = freeBlock.applyAsInt(blockStart);
		cardTan = box(mod, "card_tan", "cardboard_card_tan", b);
		cardKraft = box(mod, "card_kraft", "cardboard_card_kraft", b = freeBlock.applyAsInt(b + 1));
		cardWhite = box(mod, "card_white", "cardboard_card_white", b = freeBlock.applyAsInt(b + 1));
		tape = box(mod, "packing_tape", "packing_tape", b = freeBlock.applyAsInt(b + 1));
		printUp = box(mod, "card_print_up", "cardboard_print_up", b = freeBlock.applyAsInt(b + 1));
		printFragile = box(mod, "card_print_fragile", "cardboard_print_fragile", b = freeBlock.applyAsInt(b + 1));
		peanuts = new BlockBuilder(mod).setHardness(0.2F).setResistance(0.2F).setFlammability(30, 60)
			.setBlockSound(net.minecraft.core.sound.BlockSounds.CLOTH)
			.build("packing_peanuts", "packing_peanuts", freeBlock.applyAsInt(b + 1), bl -> new BlockLogic(bl, Materials.CLOTH));
		System.out.println("[btavillagers] Cardboard: big-box blocks " + cardTan.id() + ".." + peanuts.id());
	}

	private static Block<BlockLogic> box(String mod, String name, String texture, int id) {
		Block<BlockLogic> blk = new BlockBuilder(mod).setHardness(0.5F).setResistance(0.5F).setFlammability(30, 60)
			.setBlockSound(net.minecraft.core.sound.BlockSounds.CLOTH)
			.build(name, texture, id, bl -> new BlockLogic(bl, Materials.CLOTH));
		return blk;
	}

	// ------------------------------------------------------------------------------------------------ the terrain
	static final int AIR = 0, TAN = 1, LIGHT = 2, PINK = 3, LABEL = 4, PLAIN = 5,
		CARD_TAN = 6, CARD_KRAFT = 7, CARD_WHITE = 8, TAPE = 9, PRINT_UP = 10, PRINT_FRAGILE = 11, PEANUT = 12;
	static final int GRID = 56;

	private static long mix(long h) { h ^= h >>> 33; h *= 0xff51afd7ed558ccdL; h ^= h >>> 33; h *= 0xc4ceb9fe1a85ec53L; h ^= h >>> 33; return h; }
	static double rnd(long seed, long a, long b, long c, int salt) {
		return (mix(seed ^ mix(a * 0x9E3779B97F4A7C15L ^ mix(b * 0xC2B2AE3D27D4EB4FL ^ mix(c * 0x165667B19E3779F9L + salt)))) >>> 11) / (double) (1L << 53);
	}

	/**
	 * One box, any size from a single block to a box you could lose a house in. Big ones are shells of card: walls, a
	 * floor and (if it's shut) a lid with a strip of tape across it and down two sides; open ones have their four flaps
	 * standing up, laid out flat, or hanging. Some are full of packing peanuts, some have a smaller box inside (which may
	 * have a smaller box inside), and the odd giant one has a hole torn in its side.
	 */
	static final class Box {
		int x0, y0, z0, x1, y1, z1, mat, fh, peanuts, print, hole = -1, holeY0, holeY1;
		boolean open, tapeX, solid;
		final int[] flap = new int[4];                                    // per side (N, S, W, E): 0 none, 1 up, 2 out flat, 3 hanging
		Box(int x0, int y0, int z0, int w, int h, int d, int mat) {
			this.x0 = x0; this.y0 = y0; this.z0 = z0; this.x1 = x0 + w - 1; this.y1 = y0 + h - 1; this.z1 = z0 + d - 1; this.mat = mat;
		}
		int w() { return x1 - x0 + 1; } int h() { return y1 - y0 + 1; } int d() { return z1 - z0 + 1; }
		int reach() { return open ? fh : 0; }
		boolean overlaps(Box o) {
			return x0 <= o.x1 && o.x0 <= x1 && y0 <= o.y1 && o.y0 <= y1 && z0 <= o.z1 && o.z0 <= z1;
		}
	}

	/** A heap of boxes on one grid square (or one giant open box with things in it), and where its bridges tie on. */
	static final class Pile {
		final java.util.ArrayList<Box> boxes = new java.util.ArrayList<>();
		int minX = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
		double ax, az; int ay;
		void add(Box b) {
			boxes.add(b); int r = b.reach();
			minX = Math.min(minX, b.x0 - r); maxX = Math.max(maxX, b.x1 + r); minZ = Math.min(minZ, b.z0 - r); maxZ = Math.max(maxZ, b.z1 + r);
		}
		Box container;                                                    // a giant open box: what's in it doesn't count as in its way
		boolean free(Box c) {
			for (Box b : boxes) if (b != container && b.overlaps(c)) return false;
			return true;
		}
	}

	static boolean exists(long seed, int i, int j) { return (i == 0 && j == 0) || rnd(seed, i, j, 0, 0) < 0.78; }

	private static final ThreadLocal<java.util.LinkedHashMap<Long, Pile>> PILES = ThreadLocal.withInitial(() ->
		new java.util.LinkedHashMap<Long, Pile>(64, 0.75F, true) {
			@Override protected boolean removeEldestEntry(java.util.Map.Entry<Long, Pile> e) { return size() > 48; }
		});

	static Pile pile(long seed, int i, int j) {
		long key = mix(seed ^ mix(i * 0x9E3779B97F4A7C15L ^ (j * 0xC2B2AE3D27D4EB4FL)));
		java.util.LinkedHashMap<Long, Pile> m = PILES.get();
		Pile p = m.get(key);
		if (p == null) { p = makePile(key, i, j); m.put(key, p); }
		return p;
	}

	private static int wallMat(java.util.Random r) { double v = r.nextDouble(); return v < 0.55 ? CARD_TAN : v < 0.85 ? CARD_KRAFT : CARD_WHITE; }
	private static int smallMat(java.util.Random r) { double v = r.nextDouble(); return v < 0.5 ? TAN : v < 0.75 ? LIGHT : v < 0.92 ? PINK : LABEL; }

	/** A box of w x h x d; dressed (tape, flaps, prints) to suit its size. */
	private static Box box(java.util.Random r, int x0, int y0, int z0, int w, int h, int d, boolean mayOpen) {
		Box b = new Box(x0, y0, z0, w, h, d, w == 1 && h == 1 && d == 1 ? smallMat(r) : wallMat(r));
		b.solid = Math.min(w, Math.min(h, d)) <= 3;
		b.tapeX = w >= d;
		if (!b.solid) {
			if (b.mat == CARD_TAN && Math.min(w, d) >= 5 && r.nextDouble() < 0.6) b.print = r.nextBoolean() ? 1 : 2;
			if (mayOpen && r.nextDouble() < 0.35) {
				b.open = true; b.fh = Math.max(2, Math.min(w, d) / 2);
				for (int k = 0; k < 4; k++) { double v = r.nextDouble(); b.flap[k] = v < 0.45 ? 1 : v < 0.75 ? 2 : 3; }
			}
			if (r.nextDouble() < 0.3) b.peanuts = 1 + r.nextInt(Math.max(1, (h - 2) / 2));
		}
		return b;
	}

	/** Boxes in boxes: a closed box may hold a smaller one, which may hold a smaller one... */
	private static void nest(java.util.Random r, Pile p, Box outer) {
		if (outer.solid || outer.open || outer.peanuts > 0) return;
		int w = outer.w() - 4, h = outer.h() - 3, d = outer.d() - 4;
		if (w < 3 || h < 3 || d < 3 || r.nextDouble() < 0.45) return;
		Box in = box(r, outer.x0 + 2, outer.y0 + 1, outer.z0 + 2, w, h, d, false);
		p.boxes.add(in);
		nest(r, p, in);
	}

	/** Heap boxes on the lid of a box: a few, of any size that fits, some overhanging, each perhaps with more on it. */
	private static void heapOn(java.util.Random r, Pile p, Box under, int depth, int keepX, int keepZ) {
		if (under.open || depth > 3) return;
		int n = 1 + r.nextInt(depth == 0 ? 4 : 3);
		for (int k = 0; k < n; k++) {
			for (int tries = 0; tries < 6; tries++) {
				double v = r.nextDouble();
				int w, h, d;
				if (v < 0.25) { w = h = d = 1; }                                       // a little box
				else if (v < 0.5) { w = 2 + r.nextInt(3); d = 2 + r.nextInt(3); h = 2 + r.nextInt(3); }
				else { w = 4 + r.nextInt(Math.max(1, under.w() * 3 / 4 - 3)); d = 4 + r.nextInt(Math.max(1, under.d() * 3 / 4 - 3)); h = 3 + r.nextInt(7); }
				int x0 = under.x0 - 1 + r.nextInt(Math.max(1, under.w() - w + 3)), z0 = under.z0 - 1 + r.nextInt(Math.max(1, under.d() - d + 3));
				Box c = box(r, x0, under.y1 + 1, z0, w, h, d, true);
				if (keepX != Integer.MIN_VALUE && c.x0 - c.reach() <= keepX + 3 && c.x1 + c.reach() >= keepX - 3
					&& c.z0 - c.reach() <= keepZ + 3 && c.z1 + c.reach() >= keepZ - 3) continue;   // leave the landing clear
				if (!p.free(c)) continue;
				p.add(c); nest(r, p, c);
				if (c.w() >= 4 && c.d() >= 4) heapOn(r, p, c, depth + 1, keepX, keepZ);
				break;
			}
		}
	}

	private static Pile makePile(long key, int i, int j) {
		java.util.Random r = new java.util.Random(key);
		Pile p = new Pile();
		boolean home = i == 0 && j == 0;
		double cx = home ? 8 : i * GRID + 14 + r.nextDouble() * 28, cz = home ? 8 : j * GRID + 14 + r.nextDouble() * 28;
		int top = home ? 80 : 66 + r.nextInt(24);
		if (!home && r.nextDouble() < 0.2) {                                      // a giant open box, with things in it
			int w = 26 + r.nextInt(9), d = 26 + r.nextInt(9), h = 18 + r.nextInt(7);
			Box g = new Box((int) cx - w / 2, top - h + 7, (int) cz - d / 2, w, h, d, r.nextDouble() < 0.7 ? CARD_KRAFT : CARD_TAN);
			g.open = true; g.fh = Math.min(w, d) / 2 - 2;
			for (int k = 0; k < 4; k++) { double v = r.nextDouble(); g.flap[k] = v < 0.5 ? 1 : v < 0.8 ? 3 : 2; }
			g.peanuts = 3 + r.nextInt(4); g.print = g.mat == CARD_TAN ? 2 : 0;
			int floor = g.y0 + g.peanuts + 1;
			g.hole = r.nextInt(4); g.holeY0 = floor; g.holeY1 = floor + 3 + r.nextInt(3);   // torn open on one side
			p.add(g); p.container = g;
			p.ax = g.x0 + w / 2.0; p.az = g.z0 + d / 2.0; p.ay = g.y1;
			// a stair of boxes up the inside of one wall, so what falls in can climb out
			int rise = g.y1 - floor + 1, steps = Math.max(1, rise);
			int stepW = Math.max(1, Math.min(2, (w - 6) / steps));
			int zs = g.z0 + 2 + r.nextInt(Math.max(1, d - 8));
			for (int k = 0; k < steps; k++) {
				int sx = g.x1 - 1 - stepW * (steps - k);
				if (sx <= g.x0) continue;
				Box st = new Box(sx, floor, zs, stepW, k + 1, 3, smallMat(r));
				st.solid = true; st.mat = k % 3 == 0 ? CARD_TAN : k % 3 == 1 ? CARD_WHITE : CARD_KRAFT; st.tapeX = false;
				p.boxes.add(st);
			}
			// and boxes tipped in on the peanuts
			Box inner = new Box(g.x0 + 2, floor - 1, g.z0 + 2, w - 4, 1, d - 4, CARD_TAN);   // the peanuts' surface, to heap on (not drawn)
			int n = 4 + r.nextInt(5);
			for (int k = 0; k < n; k++)
				for (int tries = 0; tries < 10; tries++) {
					int bw = 3 + r.nextInt(8), bd = 3 + r.nextInt(8), bh = 3 + r.nextInt(7);
					Box c = box(r, inner.x0 + r.nextInt(Math.max(1, inner.w() - bw)), floor, inner.z0 + r.nextInt(Math.max(1, inner.d() - bd)), bw, bh, bd, true);
					if (c.x1 >= g.x1 - 1 - stepW * steps - 1 && c.z0 <= zs + 3 && c.z1 >= zs - 1) continue;   // not on the stair
					if (!p.free(c)) continue;
					p.add(c); nest(r, p, c);
					if (c.w() >= 4 && c.d() >= 4) heapOn(r, p, c, 2, Integer.MIN_VALUE, 0);
					break;
				}
			return p;
		}
		// a heap: one big box to stand on, boxes piled on its lid, and a few hanging under it, smaller as they go down
		int w = home ? 17 : 10 + r.nextInt(15), d = home ? 17 : 10 + r.nextInt(15), h = home ? 8 : 6 + r.nextInt(9);
		Box base = box(r, (int) Math.round(cx) - w / 2, top - h + 1, (int) Math.round(cz) - d / 2, w, h, d, false);
		if (home) { base.mat = CARD_TAN; base.print = 1; base.peanuts = 0; }
		p.add(base); nest(r, p, base);
		p.ax = base.x0 + w / 2.0; p.az = base.z0 + d / 2.0; p.ay = base.y1;
		Box below = base;
		for (int k = 0, n = 1 + r.nextInt(3); k < n && below.w() > 5 && below.d() > 5; k++) {
			int bw = Math.max(3, (int) (below.w() * (0.5 + r.nextDouble() * 0.35))), bd = Math.max(3, (int) (below.d() * (0.5 + r.nextDouble() * 0.35)));
			int bh = 3 + r.nextInt(6);
			Box c = box(r, below.x0 + r.nextInt(Math.max(1, below.w() - bw + 1)), below.y0 - bh, below.z0 + r.nextInt(Math.max(1, below.d() - bd + 1)), bw, bh, bd, false);
			p.add(c); nest(r, p, c);
			below = c;
		}
		heapOn(r, p, base, 0, home ? 8 : Integer.MIN_VALUE, 8);
		if (!home && r.nextDouble() < 0.5) {                                     // a tall stack of boxes off to one side
			int sw = 3 + r.nextInt(4), sd = 3 + r.nextInt(4), y = base.y1 + 1;
			int sx = r.nextBoolean() ? base.x0 : base.x1 - sw + 1, sz = r.nextBoolean() ? base.z0 : base.z1 - sd + 1;
			for (int k = 0, n = 3 + r.nextInt(4); k < n; k++) {
				int sh = 2 + r.nextInt(3);
				Box c = box(r, sx + r.nextInt(3) - 1, y, sz + r.nextInt(3) - 1, sw, sh, sd, false);
				if (!p.free(c)) break;
				p.add(c); y += sh;
			}
		}
		return p;
	}

	private static void put(int[] col, int y, int m) { if (y > 0 && y < col.length) col[y] = m; }
	private static void putIfAir(int[] col, int y, int m) { if (y > 0 && y < col.length && col[y] == AIR) col[y] = m; }

	/** Draws what of box b stands in the column at (x, z). */
	private static void draw(Box b, int x, int z, int[] col) {
		boolean in = x >= b.x0 && x <= b.x1 && z >= b.z0 && z <= b.z1;
		if (in) {
			if (b.solid) {
				for (int y = b.y0; y <= b.y1; y++) put(col, y, b.mat);
				boolean line = b.tapeX ? z == (b.z0 + b.z1) / 2 : x == (b.x0 + b.x1) / 2;
				if (b.w() * b.d() > 1 && line && b.h() > 1) put(col, b.y1, TAPE);
				return;
			}
			boolean edge = x == b.x0 || x == b.x1 || z == b.z0 || z == b.z1;
			int zc = (b.z0 + b.z1) / 2, xc = (b.x0 + b.x1) / 2;
			if (edge) {
				int side = z == b.z0 ? 0 : z == b.z1 ? 1 : x == b.x0 ? 2 : 3;
				boolean corner = (x == b.x0 || x == b.x1) && (z == b.z0 || z == b.z1);
				for (int y = b.y0; y <= b.y1; y++) put(col, y, b.mat);
				if (b.hole >= 0 && !corner && side == b.hole) {                       // the tear
					int along = side < 2 ? x - xc : z - zc;
					int half = 2 + (int) (Math.abs(Math.sin(along * 1.7 + b.x0)) * 1.5);
					if (Math.abs(along) <= half)
						for (int y = b.holeY0; y <= b.holeY1 - (Math.abs(along) == half ? 1 : 0); y++) put(col, y, AIR);
				}
				if (b.print > 0 && !corner && (side < 2 ? x == xc : z == zc) && !(b.hole == side)) put(col, (b.y0 + b.y1 + 1) / 2, b.print == 1 ? PRINT_UP : PRINT_FRAGILE);
				if (!b.open) {                                                        // the tape, down the two ends
					boolean onLine = b.tapeX ? (z == zc && (x == b.x0 || x == b.x1)) : (x == xc && (z == b.z0 || z == b.z1));
					if (onLine) for (int y = b.y1 - 2; y <= b.y1; y++) put(col, y, TAPE);
				} else if (!corner && b.flap[side] == 1) {                            // flaps standing up
					for (int y = b.y1 + 1; y <= b.y1 + b.fh; y++) put(col, y, b.mat);
				}
			} else {
				put(col, b.y0, b.mat);
				for (int y = b.y0 + 1; y <= Math.min(b.y1 - 1, b.y0 + b.peanuts); y++) put(col, y, PEANUT);
				if (!b.open) put(col, b.y1, (b.tapeX ? z == zc : x == xc) ? TAPE : b.mat);
			}
			return;
		}
		if (!b.open) return;
		// flaps laid out flat or hanging, past the walls (not at the corners)
		for (int side = 0; side < 4; side++) {
			int f = b.flap[side];
			if (f < 2) continue;
			int dist, along0, along1, along;
			if (side < 2) { dist = side == 0 ? b.z0 - z : z - b.z1; along = x; along0 = b.x0 + 1; along1 = b.x1 - 1; }
			else { dist = side == 2 ? b.x0 - x : x - b.x1; along = z; along0 = b.z0 + 1; along1 = b.z1 - 1; }
			if (dist < 1 || dist > b.fh || along < along0 || along > along1) continue;
			putIfAir(col, f == 2 ? b.y1 : b.y1 - dist, b.mat);
		}
	}

	/** The column at (x, z): fills col[y] with a material code. Returns the highest solid y, or -1. */
	static int column(long seed, int x, int z, int[] col) {
		java.util.Arrays.fill(col, AIR);
		int gi = Math.floorDiv(x, GRID), gj = Math.floorDiv(z, GRID);
		for (int i = gi - 1; i <= gi + 1; i++)
			for (int j = gj - 1; j <= gj + 1; j++) {
				if (!exists(seed, i, j)) continue;
				Pile p = pile(seed, i, j);
				if (x >= p.minX && x <= p.maxX && z >= p.minZ && z <= p.maxZ)
					for (Box b : p.boxes) draw(b, x, z, col);
				// strips of packing tape, east and south, to the next heap along (most of them)
				for (int k = 0; k < 2; k++) {
					int ni = i + (k == 0 ? 1 : 0), nj = j + (k == 1 ? 1 : 0);
					if (!exists(seed, ni, nj) || rnd(seed, i, j, k, 10) > 0.7) continue;
					Pile o = pile(seed, ni, nj);
					double vx = o.ax - p.ax, vz = o.az - p.az, len2 = vx * vx + vz * vz;
					double t = ((x + 0.5 - p.ax) * vx + (z + 0.5 - p.az) * vz) / len2;
					if (t < 0 || t > 1) continue;
					double px = p.ax + vx * t - (x + 0.5), pz = p.az + vz * t - (z + 0.5);
					if (px * px + pz * pz > 1.15 * 1.15) continue;
					int y = (int) Math.round(p.ay + (o.ay - p.ay) * t);
					if (y > 0 && y < col.length && col[y] == AIR && (y + 1 >= col.length || col[y + 1] == AIR || col[y + 1] == TAPE)) col[y] = TAPE;
				}
			}
		// loose boxes drifting in the void, from a single box to one a few blocks across
		int cx = Math.floorDiv(x, 10), cz = Math.floorDiv(z, 10);
		for (int cy = 3; cy < 14; cy++) {
			for (int ox = -1; ox <= 0; ox++) for (int oz = -1; oz <= 0; oz++) {
				int ax = cx + ox, az = cz + oz;
				if (rnd(seed, ax, cy, az, 11) > 0.04) continue;
				int s = 1 + (int) (Math.pow(rnd(seed, ax, cy, az, 15), 2) * 5);
				int bx = ax * 10 + (int) (rnd(seed, ax, cy, az, 12) * 9), bz = az * 10 + (int) (rnd(seed, ax, cy, az, 13) * 9), by = cy * 10 + (int) (rnd(seed, ax, cy, az, 14) * 8);
				if (x < bx || x >= bx + s || z < bz || z >= bz + s) continue;
				int h = Math.max(1, s - (int) (rnd(seed, ax, cy, az, 16) * 2));
				int m = s == 1 ? boxAt(seed, bx, by, bz) : new int[]{CARD_TAN, CARD_KRAFT, CARD_WHITE}[(int) (rnd(seed, ax, cy, az, 17) * 3)];
				for (int y = by; y < by + h; y++) putIfAir(col, y, m);
				if (s > 1 && x == bx + s / 2 && col[by + h - 1] != TAPE && by + h - 1 > 0 && by + h - 1 < col.length) col[by + h - 1] = TAPE;
			}
		}
		for (int y = col.length - 1; y > 0; y--) if (col[y] != AIR) return y;
		return -1;
	}

	/** Which box a block is: mostly plain tan, some lighter, some pinker, the odd one labelled. */
	static int boxAt(long seed, int x, int y, int z) {
		double r = rnd(seed, x, y, z, 20);
		return r < 0.5 ? TAN : r < 0.75 ? LIGHT : r < 0.92 ? PINK : LABEL;
	}

	static int[] palette() {
		int[] p = new int[13];
		p[TAN] = boxTan.id(); p[LIGHT] = boxLight.id(); p[PINK] = boxPink.id(); p[LABEL] = boxLabel.id(); p[PLAIN] = plain.id();
		int pl = plain.id();
		p[CARD_TAN] = cardTan != null ? cardTan.id() : pl; p[CARD_KRAFT] = cardKraft != null ? cardKraft.id() : pl;
		p[CARD_WHITE] = cardWhite != null ? cardWhite.id() : pl; p[TAPE] = tape != null ? tape.id() : pl;
		p[PRINT_UP] = printUp != null ? printUp.id() : pl; p[PRINT_FRAGILE] = printFragile != null ? printFragile.id() : pl;
		p[PEANUT] = peanuts != null ? peanuts.id() : pl;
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
