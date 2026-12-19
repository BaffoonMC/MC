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
	/** The plazas' pale cards, each with a darker shade for a box's edges; steps; a shipping label; a green "UP"; purple haze. */
	public static Block<BlockLogic> cream, creamEdge, sand, sandEdge, blush, blushEdge, grey, greyEdge, step, label, upGreen, haze;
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
		b = peanuts.id();
		String[] names = {"card_cream", "card_cream_edge", "card_sand", "card_sand_edge", "card_blush", "card_blush_edge", "card_grey", "card_grey_edge", "card_step", "card_label", "card_print_up_green", "purple_haze"};
		Block<BlockLogic>[] made = new Block[names.length];
		for (int k = 0; k < names.length; k++) made[k] = box(mod, names[k], "cardboard_" + names[k], b = freeBlock.applyAsInt(b + 1));
		cream = made[0]; creamEdge = made[1]; sand = made[2]; sandEdge = made[3]; blush = made[4]; blushEdge = made[5];
		grey = made[6]; greyEdge = made[7]; step = made[8]; label = made[9]; upGreen = made[10]; haze = made[11];
		System.out.println("[btavillagers] Cardboard: big-box blocks " + cardTan.id() + ".." + haze.id());
	}

	private static Block<BlockLogic> box(String mod, String name, String texture, int id) {
		Block<BlockLogic> blk = new BlockBuilder(mod).setHardness(0.5F).setResistance(0.5F).setFlammability(30, 60)
			.setBlockSound(net.minecraft.core.sound.BlockSounds.CLOTH)
			.build(name, texture, id, bl -> new BlockLogic(bl, Materials.CLOTH));
		return blk;
	}

	// ------------------------------------------------------------------------------------------------ the terrain
	static final int AIR = 0, TAN = 1, LIGHT = 2, PINK = 3, LABEL = 4, PLAIN = 5,
		CARD_TAN = 6, CARD_KRAFT = 7, CARD_WHITE = 8, TAPE = 9, PRINT_UP = 10, PRINT_FRAGILE = 11, PEANUT = 12,
		CREAM = 13, CREAM_E = 14, SAND = 15, SAND_E = 16, BLUSH = 17, BLUSH_E = 18, GREY = 19, GREY_E = 20, STEP = 21, LABEL2 = 22, UP_GREEN = 23, HAZE = 24;
	static final int GRID = 84;

	private static long mix(long h) { h ^= h >>> 33; h *= 0xff51afd7ed558ccdL; h ^= h >>> 33; h *= 0xc4ceb9fe1a85ec53L; h ^= h >>> 33; return h; }
	static double rnd(long seed, long a, long b, long c, int salt) {
		return (mix(seed ^ mix(a * 0x9E3779B97F4A7C15L ^ mix(b * 0xC2B2AE3D27D4EB4FL ^ mix(c * 0x165667B19E3779F9L + salt)))) >>> 11) / (double) (1L << 53);
	}

	/**
	 * One box of a plaza: a footprint, a lid height, how far down it reaches, and its card. Boxes four or more blocks
	 * each way have their twelve edges picked out in the darker shade of their card, and a seam down the lid, so they
	 * read as boxes; smaller ones are told apart by colour.
	 */
	static final class PBox {
		final int x0, z0, x1, z1; int card;
		int top, bottom, kind, print = -1, printSide;                    // kind: 0 plain, 1 open, 2 pyramid lid
		PBox(int x0, int z0, int x1, int z1, int card) { this.x0 = x0; this.z0 = z0; this.x1 = x1; this.z1 = z1; this.card = card; }
		int w() { return x1 - x0 + 1; } int d() { return z1 - z0 + 1; }
		boolean outlined() { return w() >= 4 && d() >= 4 && top - bottom >= 3; }
	}

	/**
	 * A plaza: one wide floating island of boxes packed side by side, their lids at different heights in terraces,
	 * flights of steps between the terraces, a big box with its flaps folded up into a stepped peak in the middle,
	 * and the underside hanging down in boxes, deepest in the middle.
	 */
	static final class Plaza {
		int ox, oz, n;                                                     // the square it covers
		int[] owner, stair;                                                // per column: which box; the top of a step there (or MIN)
		final java.util.ArrayList<PBox> boxes = new java.util.ArrayList<>();
		final java.util.ArrayList<PBox> stacked = new java.util.ArrayList<>();   // boxes sat on other boxes' lids
		double ax, az; int ay;                                             // where its tape strips tie on
		int[] haze;                                                        // cx, cy, cz, r of purple haze under it
		int at(int x, int z) { int i = x - ox, j = z - oz; return i < 0 || j < 0 || i >= n || j >= n ? -1 : i * n + j; }
	}

	static final int[][] CARDS = {{CREAM, CREAM_E}, {SAND, SAND_E}, {BLUSH, BLUSH_E}, {GREY, GREY_E}};

	static boolean exists(long seed, int i, int j) { return (i == 0 && j == 0) || rnd(seed, i, j, 0, 0) < 0.82; }

	private static final ThreadLocal<java.util.LinkedHashMap<Long, Plaza>> PLAZAS = ThreadLocal.withInitial(() ->
		new java.util.LinkedHashMap<Long, Plaza>(32, 0.75F, true) {
			@Override protected boolean removeEldestEntry(java.util.Map.Entry<Long, Plaza> e) { return size() > 24; }
		});

	static Plaza plaza(long seed, int i, int j) {
		long key = mix(seed ^ mix(i * 0x9E3779B97F4A7C15L ^ (j * 0xC2B2AE3D27D4EB4FL)));
		java.util.LinkedHashMap<Long, Plaza> m = PLAZAS.get();
		Plaza p = m.get(key);
		if (p == null) { p = makePlaza(key, i, j); m.put(key, p); }
		return p;
	}

	private static Plaza makePlaza(long key, int i, int j) {
		java.util.Random r = new java.util.Random(key);
		boolean home = i == 0 && j == 0;
		Plaza p = new Plaza();
		double cx = home ? 8 : i * GRID + 30 + r.nextDouble() * (GRID - 60), cz = home ? 8 : j * GRID + 30 + r.nextDouble() * (GRID - 60);
		double R = home ? 26 : 20 + r.nextDouble() * 14;
		int base = home ? 76 : 64 + r.nextInt(22);
		double ph1 = r.nextDouble() * 6.28, ph2 = r.nextDouble() * 6.28, ph3 = r.nextDouble() * 6.28;
		p.n = (int) Math.ceil(R * 2 + 10); p.ox = (int) Math.floor(cx) - p.n / 2; p.oz = (int) Math.floor(cz) - p.n / 2;
		p.owner = new int[p.n * p.n]; p.stair = new int[p.n * p.n];
		java.util.Arrays.fill(p.owner, -1); java.util.Arrays.fill(p.stair, Integer.MIN_VALUE);
		boolean[] in = new boolean[p.n * p.n];
		for (int a = 0; a < p.n; a++) for (int b = 0; b < p.n; b++) {
			double dx = p.ox + a + 0.5 - cx, dz = p.oz + b + 0.5 - cz, ang = Math.atan2(dz, dx);
			double edge = R * (1.0 + 0.14 * Math.sin(ang * 3 + ph1) + 0.08 * Math.sin(ang * 5 + ph2));
			in[a * p.n + b] = dx * dx + dz * dz < edge * edge;
		}
		// the centre piece: a big box, its flaps folded up into a stepped peak
		int pw = home ? 11 : 9 + 2 * r.nextInt(3), pcx = (int) Math.floor(cx) - p.ox - pw / 2, pcz = (int) Math.floor(cz) - p.oz - pw / 2;
		if (home) { pcx += 9; pcz += 9; }                                  // off to one side of where you arrive
		{
			PBox pyr = new PBox(p.ox + pcx, p.oz + pcz, p.ox + pcx + pw - 1, p.oz + pcz + pw - 1, 0);
			pyr.kind = 2; pyr.top = base + 4;
			double rr = Math.hypot(pyr.x0 + pw / 2.0 - cx, pyr.z0 + pw / 2.0 - cz) / R;
			pyr.bottom = base - 2 - (int) Math.round(Math.max(0, 1 - rr * rr) * 12);
			p.boxes.add(pyr);
			for (int q = 0; q < pw; q++) for (int t = 0; t < pw; t++) { int kk = (pcx + q) * p.n + pcz + t; if (kk >= 0 && kk < p.owner.length) p.owner[kk] = 0; }
		}
		// pack the rest with boxes of every size, scanning row by row
		for (int a = 0; a < p.n; a++) for (int b = 0; b < p.n; b++) {
			int k = a * p.n + b;
			if (!in[k] || p.owner[k] >= 0) continue;
			int w, d;
			{ double v = r.nextDouble(); w = v < 0.3 ? 2 + r.nextInt(2) : v < 0.8 ? 4 + r.nextInt(3) : 6 + r.nextInt(4); v = r.nextDouble(); d = v < 0.3 ? 2 + r.nextInt(2) : v < 0.8 ? 4 + r.nextInt(3) : 6 + r.nextInt(4); }
			int ww = 0;                                                    // grow it as far as there's room, up to w x d
			while (ww < w && a + ww < p.n && in[(a + ww) * p.n + b] && p.owner[(a + ww) * p.n + b] < 0) ww++;
			int dd = 0;
			outer:
			while (dd < d && b + dd < p.n) {
				for (int q = 0; q < ww; q++) { int kk = (a + q) * p.n + b + dd; if (!in[kk] || p.owner[kk] >= 0) break outer; }
				dd++;
			}
			PBox bx = new PBox(p.ox + a, p.oz + b, p.ox + a + ww - 1, p.oz + b + dd - 1, r.nextInt(4));
			int idx = p.boxes.size();
			p.boxes.add(bx);
			for (int q = 0; q < ww; q++) for (int s = 0; s < dd; s++) p.owner[(a + q) * p.n + b + s] = idx;
			// its lid: on a terrace of the plaza (rolling, stepped), give or take one
			double bxc = bx.x0 + bx.w() / 2.0 - cx, bzc = bx.z0 + bx.d() / 2.0 - cz;
			double v = 0.5 + 0.28 * Math.sin(bxc * 0.11 + ph3) * Math.cos(bzc * 0.09 - ph1) + 0.22 * Math.sin((bxc + bzc) * 0.07 + ph2);
			int level = new int[]{0, 3, 6, 10}[Math.max(0, Math.min(3, (int) (v * 4)))];
			bx.top = base + level + r.nextInt(3) - (r.nextDouble() < 0.15 ? 2 : 0);
			double rr = Math.sqrt(bxc * bxc + bzc * bzc) / R;
			bx.bottom = base - 2 - (int) Math.round(Math.max(0, 1 - rr * rr) * (8 + r.nextInt(5))) - r.nextInt(2);
			if (home && Math.abs(bx.x0 + bx.w() / 2.0 - 8) < 6 && Math.abs(bx.z0 + bx.d() / 2.0 - 8) < 6) bx.top = base;   // a level spot to land on
			if (bx.w() >= 4 && bx.d() >= 4 && r.nextDouble() < 0.1) bx.kind = 1;
			if (bx.top - bx.bottom >= 3 && r.nextDouble() < 0.5) { bx.printSide = r.nextInt(4); double pv = r.nextDouble(); bx.print = pv < 0.5 ? 0 : 1; }
		}
		// boxes stacked on boxes: here and there a smaller one on a lid, now and then a third on that
		for (int q = 1, nb = p.boxes.size(); q < nb; q++) {
			PBox under = p.boxes.get(q);
			if (under.kind != 0 || under.w() < 3 || under.d() < 3 || r.nextDouble() > 0.22) continue;
			for (int lvl = 0; lvl < 3 && under.w() >= 3 && under.d() >= 3; lvl++) {
				int w = 2 + r.nextInt(Math.max(1, under.w() - 1)), d = 2 + r.nextInt(Math.max(1, under.d() - 1));
				w = Math.min(w, under.w()); d = Math.min(d, under.d());
				int x0 = under.x0 + r.nextInt(under.w() - w + 1), z0 = under.z0 + r.nextInt(under.d() - d + 1);
				PBox up = new PBox(x0, z0, x0 + w - 1, z0 + d - 1, r.nextInt(4));
				up.bottom = under.top + 1; up.top = up.bottom + 1 + r.nextInt(4);
				if (up.top - up.bottom >= 3 && r.nextDouble() < 0.4) { up.printSide = r.nextInt(4); up.print = r.nextInt(2); }
				p.stacked.add(up);
				if (r.nextDouble() < 0.6) break;
				under = up;
			}
		}
		// flights of steps, from a lid down onto lower boxes beside it
		for (PBox bx : p.boxes) {
			if (bx.kind == 2 || r.nextDouble() < 0.35) continue;
			for (int side = 0; side < 4; side++) {
				int mx = (bx.x0 + bx.x1) / 2, mz = (bx.z0 + bx.z1) / 2;
				int dx = side == 2 ? -1 : side == 3 ? 1 : 0, dz = side == 0 ? -1 : side == 1 ? 1 : 0;
				int sx = side == 2 ? bx.x0 - 1 : side == 3 ? bx.x1 + 1 : mx, sz = side == 0 ? bx.z0 - 1 : side == 1 ? bx.z1 + 1 : mz;
				int k0 = p.at(sx, sz);
				if (k0 < 0 || p.owner[k0] < 0) continue;
				int low = p.boxes.get(p.owner[k0]).top;
				int rise = bx.top - low;
				if (rise < 2 || rise > 8) continue;
				int half = Math.min(1, ((dx != 0 ? bx.d() : bx.w()) - 1) / 2);
				for (int step = 1; step < rise; step++) {
					boolean ok = false;
					for (int o = -half; o <= half; o++) {
						int x = sx + dx * (step - 1) + (dx == 0 ? o : 0), z = sz + dz * (step - 1) + (dz == 0 ? o : 0);
						int k = p.at(x, z);
						if (k < 0 || p.owner[k] < 0) continue;
						int y = bx.top - step;
						if (p.boxes.get(p.owner[k]).top >= y) continue;
						p.stair[k] = Math.max(p.stair[k], y); ok = true;
					}
					if (!ok) break;
				}
				break;                                                     // one flight per box
			}
		}
		PBox start = p.boxes.get(Math.max(0, p.owner[p.at((int) Math.floor(cx), (int) Math.floor(cz)) < 0 ? 0 : p.at((int) Math.floor(cx), (int) Math.floor(cz))]));
		p.ax = cx; p.az = cz; p.ay = start.top;
		// purple haze drifting under it
		int nh = 5 + r.nextInt(5); p.haze = new int[nh * 4];
		for (int h = 0; h < nh; h++) {                                     // banked round its underside, and some drifting deeper
			boolean deep = h % 3 == 2;
			double a = r.nextDouble() * 6.28, d = deep ? r.nextDouble() * R * 1.3 : R * (0.75 + r.nextDouble() * 0.45);
			p.haze[h * 4] = (int) (cx + Math.cos(a) * d); p.haze[h * 4 + 2] = (int) (cz + Math.sin(a) * d);
			p.haze[h * 4 + 1] = deep ? base - 26 - r.nextInt(22) : base - 7 - r.nextInt(12); p.haze[h * 4 + 3] = 4 + r.nextInt(6);
		}
		return p;
	}

	private static void put(int[] col, int y, int m) { if (y > 0 && y < col.length) col[y] = m; }
	private static void putIfAir(int[] col, int y, int m) { if (y > 0 && y < col.length && col[y] == AIR) col[y] = m; }

	/** A solid box's column, its edges in the darker card. */
	private static void boxColumn(int[] col, int x, int z, int x0, int z0, int x1, int z1, int y0, int y1, int card, boolean outline) {
		int face = CARDS[card][0], edge = CARDS[card][1];
		boolean onX = x == x0 || x == x1, onZ = z == z0 || z == z1;
		boolean seam = outline && x1 - x0 >= 3 && z1 - z0 >= 3 && !onX && !onZ
			&& ((x1 - x0) >= (z1 - z0) ? z == (z0 + z1) / 2 : x == (x0 + x1) / 2);   // where the lid's flaps meet
		for (int y = y0; y <= y1; y++) {
			boolean onY = y == y0 || y == y1;
			boolean e = outline && ((onX && onZ) || (onX && onY) || (onZ && onY) || (seam && y == y1));
			put(col, y, e ? edge : face);
		}
	}

	private static void drawPlaza(Plaza p, int x, int z, int[] col) {
		int k = p.at(x, z);
		if (k < 0 || p.owner[k] < 0) return;
		PBox b = p.boxes.get(p.owner[k]);
		boolean out = b.outlined();
		boxColumn(col, x, z, b.x0, b.z0, b.x1, b.z1, b.bottom, b.top, b.card, out);
		int edge = CARDS[b.card][1], face = CARDS[b.card][0];
		boolean onX = x == b.x0 || x == b.x1, onZ = z == b.z0 || z == b.z1;
		if (b.kind == 1) {                                                 // open: hollow inside, two flaps standing up
			boolean flapsX = b.w() >= b.d();
			if (!onX && !onZ) { for (int y = b.top - 2; y <= b.top; y++) put(col, y, AIR); put(col, b.top - 3, face); }
			else if (!(onX && onZ) && (flapsX ? onZ : onX)) { put(col, b.top + 1, face); put(col, b.top + 2, edge); }
		} else if (b.kind == 2) {                                          // the flaps folded up into a stepped peak
			for (int s = 1; s <= b.w() / 2; s++) {
				int x0 = b.x0 + s, x1 = b.x1 - s, z0 = b.z0 + s, z1 = b.z1 - s;
				if (x < x0 || x > x1 || z < z0 || z > z1) break;
				boolean rim = x == x0 || x == x1 || z == z0 || z == z1, diag = Math.abs(x - z - (b.x0 - b.z0)) == 0 || Math.abs((x - b.x0) - (b.z1 - z)) == 0;
				put(col, b.top + s, rim || diag ? edge : face);
			}
		} else if (b.print >= 0 && !(onX && onZ)) {                        // a printed mark on one side
			int side = b.printSide;
			boolean onSide = side == 0 ? z == b.z0 && x == (b.x0 + b.x1) / 2 : side == 1 ? z == b.z1 && x == (b.x0 + b.x1) / 2
				: side == 2 ? x == b.x0 && z == (b.z0 + b.z1) / 2 : x == b.x1 && z == (b.z0 + b.z1) / 2;
			if (onSide) put(col, b.top - 1 - (out ? 0 : 0), b.print == 0 ? UP_GREEN : LABEL2);
		}
		if (p.stair[k] != Integer.MIN_VALUE) for (int y = b.top + 1; y <= p.stair[k]; y++) put(col, y, STEP);
		for (PBox s : p.stacked) {
			if (x < s.x0 || x > s.x1 || z < s.z0 || z > s.z1) continue;
			boxColumn(col, x, z, s.x0, s.z0, s.x1, s.z1, s.bottom, s.top, s.card, s.w() >= 4 && s.d() >= 4 && s.top - s.bottom >= 3);
			boolean sx = x == s.x0 || x == s.x1, sz = z == s.z0 || z == s.z1;
			if (s.print >= 0 && !(sx && sz)) {
				int side = s.printSide;
				boolean onSide = side == 0 ? z == s.z0 && x == (s.x0 + s.x1) / 2 : side == 1 ? z == s.z1 && x == (s.x0 + s.x1) / 2
					: side == 2 ? x == s.x0 && z == (s.z0 + s.z1) / 2 : x == s.x1 && z == (s.z0 + s.z1) / 2;
				if (onSide) put(col, (s.top + s.bottom + 1) / 2, s.print == 0 ? UP_GREEN : LABEL2);
			}
		}
	}

	/** The column at (x, z): fills col[y] with a material code. Returns the highest solid y, or -1. */
	static int column(long seed, int x, int z, int[] col) {
		java.util.Arrays.fill(col, AIR);
		int gi = Math.floorDiv(x, GRID), gj = Math.floorDiv(z, GRID);
		for (int i = gi - 1; i <= gi + 1; i++)
			for (int j = gj - 1; j <= gj + 1; j++) {
				if (!exists(seed, i, j)) continue;
				Plaza p = plaza(seed, i, j);
				drawPlaza(p, x, z, col);
				for (int h = 0; h < p.haze.length; h += 4) {                    // haze: lumpy purple blobs, made of cubes
					int hx = p.haze[h], hy = p.haze[h + 1], hz = p.haze[h + 2], hr = p.haze[h + 3];
					double dx = x - hx, dz = z - hz;
					if (dx * dx + dz * dz > hr * hr * 1.6) continue;
					for (int y = hy - hr; y <= hy + hr; y++) {
						double dy = (y - hy) * 1.6, lump = hr * (0.8 + 0.25 * Math.sin(x * 0.9 + y * 1.3) * Math.cos(z * 0.8));
						if (dx * dx + dy * dy + dz * dz < lump * lump) putIfAir(col, y, HAZE);
					}
				}
				// strips of packing tape to the next plaza along, east and south (most of them)
				for (int k = 0; k < 2; k++) {
					int ni = i + (k == 0 ? 1 : 0), nj = j + (k == 1 ? 1 : 0);
					if (!exists(seed, ni, nj) || rnd(seed, i, j, k, 10) > 0.75) continue;
					Plaza o = plaza(seed, ni, nj);
					double vx = o.ax - p.ax, vz = o.az - p.az, len2 = vx * vx + vz * vz;
					double t = ((x + 0.5 - p.ax) * vx + (z + 0.5 - p.az) * vz) / len2;
					if (t < 0 || t > 1) continue;
					double px = p.ax + vx * t - (x + 0.5), pz = p.az + vz * t - (z + 0.5);
					if (px * px + pz * pz > 1.15 * 1.15) continue;
					int y = (int) Math.round(p.ay + (o.ay - p.ay) * t);
					if (y > 0 && y < col.length && col[y] == AIR && (y + 1 >= col.length || col[y + 1] == AIR)) col[y] = TAPE;
				}
			}
		// loose boxes drifting in the void, from a single block to six across
		int cx = Math.floorDiv(x, 12), cz = Math.floorDiv(z, 12);
		for (int cy = 2; cy < 12; cy++) {
			for (int ox = -1; ox <= 0; ox++) for (int oz = -1; oz <= 0; oz++) {
				int ax = cx + ox, az = cz + oz;
				if (rnd(seed, ax, cy, az, 11) > 0.035) continue;
				int s = 1 + (int) (Math.pow(rnd(seed, ax, cy, az, 15), 1.6) * 6);
				int sd = Math.max(1, s + (int) (rnd(seed, ax, cy, az, 18) * 3) - 1), sh = Math.max(1, s - (int) (rnd(seed, ax, cy, az, 16) * 2));
				int bx = ax * 12 + (int) (rnd(seed, ax, cy, az, 12) * 10), bz = az * 12 + (int) (rnd(seed, ax, cy, az, 13) * 10), by = cy * 12 + (int) (rnd(seed, ax, cy, az, 14) * 9);
				if (x < bx || x >= bx + s || z < bz || z >= bz + sd) continue;
				int card = (int) (rnd(seed, ax, cy, az, 17) * 4);
				int[] tmp = new int[col.length];
				boxColumn(tmp, x, z, bx, bz, bx + s - 1, bz + sd - 1, by, by + sh - 1, card, s >= 4 && sd >= 4 && sh >= 4);
				for (int y = by; y < by + sh && y < col.length; y++) if (y > 0 && col[y] == AIR) col[y] = tmp[y];
			}
		}
		for (int y = col.length - 1; y > 0; y--) if (col[y] != AIR && col[y] != HAZE) return y;
		return -1;
	}

	/** Which box a block is: mostly plain tan, some lighter, some pinker, the odd one labelled. */
	static int boxAt(long seed, int x, int y, int z) {
		double r = rnd(seed, x, y, z, 20);
		return r < 0.5 ? TAN : r < 0.75 ? LIGHT : r < 0.92 ? PINK : LABEL;
	}

	static int[] palette() {
		int[] p = new int[25];
		p[TAN] = boxTan.id(); p[LIGHT] = boxLight.id(); p[PINK] = boxPink.id(); p[LABEL] = boxLabel.id(); p[PLAIN] = plain.id();
		int pl = plain.id();
		p[CARD_TAN] = cardTan != null ? cardTan.id() : pl; p[CARD_KRAFT] = cardKraft != null ? cardKraft.id() : pl;
		p[CARD_WHITE] = cardWhite != null ? cardWhite.id() : pl; p[TAPE] = tape != null ? tape.id() : pl;
		p[PRINT_UP] = printUp != null ? printUp.id() : pl; p[PRINT_FRAGILE] = printFragile != null ? printFragile.id() : pl;
		p[PEANUT] = peanuts != null ? peanuts.id() : pl;
		Block<?>[] pale = {cream, creamEdge, sand, sandEdge, blush, blushEdge, grey, greyEdge, step, label, upGreen, haze};
		for (int k = 0; k < pale.length; k++) p[CREAM + k] = pale[k] != null ? pale[k].id() : pl;
		return p;
	}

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

	/** Somewhere to stand on arrival: a level box lid on the plaza nearest the spot you left from (scaled in, like the Nether). */
	static double[] landing(long seed, double fromX, double fromZ) {
		int[] col = new int[160];
		double tx = fromX / 8.0, tz = fromZ / 8.0;
		int gi = Math.floorDiv((int) Math.floor(tx), GRID), gj = Math.floorDiv((int) Math.floor(tz), GRID);
		for (int ring = 0; ring < 6; ring++)
			for (int i = gi - ring; i <= gi + ring; i++)
				for (int j = gj - ring; j <= gj + ring; j++) {
					if (Math.max(Math.abs(i - gi), Math.abs(j - gj)) != ring || !exists(seed, i, j)) continue;
					Plaza p = plaza(seed, i, j);
					for (int rr = 0; rr < p.n / 2; rr++)                        // out from its middle
						for (int a = 0; a < Math.max(1, rr * 6); a++) {
							double ang = a * 2 * Math.PI / Math.max(1, rr * 6);
							int x = (int) Math.floor(p.ax + Math.cos(ang) * rr), z = (int) Math.floor(p.az + Math.sin(ang) * rr);
							int k = p.at(x, z);
							if (k < 0 || p.owner[k] < 0) continue;
							PBox b = p.boxes.get(p.owner[k]);
							if (b.kind != 0 || p.stair[k] != Integer.MIN_VALUE || x == b.x0 || x == b.x1 || z == b.z0 || z == b.z1) continue;
							int top = column(seed, x, z, col);
							if (top == b.top && col[top + 1] == AIR && col[top + 2] == AIR) return new double[]{x + 0.5, top + 1, z + 0.5};
						}
				}
		int top = column(seed, 8, 8, col);
		return new double[]{8.5, Math.max(top, 80) + 1, 8.5};
	}
}
