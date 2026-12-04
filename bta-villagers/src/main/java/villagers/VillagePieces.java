package villagers;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The village's buildings: the vanilla plains village pieces, converted by tools/village_from_litematic.py into
 * assets/btavillagers/village/pieces.txt. Each piece is a stack of layers (bottom first; layer 0 sits at ground
 * level and replaces the top block); in a layer, each row runs left to right, front row (the door side, north)
 * first. Each character is one block from the piece's palette ('.' = leave the ground / air above it).
 */
public final class VillagePieces {
	private VillagePieces() {}

	/** One kind of block in a piece: a Blocks field, its data value, and how that turns with the piece. */
	public static final class Spec {
		public final String field;
		public final int meta;
		public final String mode;    // "-", stairs, door, wtorch, ladder, bed, chest, furnace, gate, trap, log
		public final int dir;        // for turning blocks: the direction that matters, in the piece (0 N, 1 E, 2 S, 3 W)
		public final int flags;      // extra data bits (top half, open, hinge, bed head)

		Spec(String field, int meta, String mode, int dir, int flags) {
			this.field = field; this.meta = meta; this.mode = mode; this.dir = dir; this.flags = flags;
		}
	}

	/** Where a villager lives in the piece; profession -2 means any trade. */
	public static final class Spawn {
		public final int x, y, z, profession;
		Spawn(int x, int y, int z, int profession) { this.x = x; this.y = y; this.z = z; this.profession = profession; }
	}

	public static final class Piece {
		public final String name, kind;
		public final int width, depth, height, doorX, doorZ;
		public final char[][][] layers;              // [y][z][x]
		public final Map<Character, Spec> palette = new HashMap<>();
		public final List<Spawn> spawns = new ArrayList<>();

		Piece(String name, String kind, int width, int depth, int height, int doorX, int doorZ) {
			this.name = name; this.kind = kind; this.width = width; this.depth = depth; this.height = height;
			this.doorX = doorX; this.doorZ = doorZ;
			this.layers = new char[height][depth][];
		}
	}

	public static final List<Piece> CENTRES = new ArrayList<>(), HOMES = new ArrayList<>(), FARMS = new ArrayList<>(),
		DECOR = new ArrayList<>(), LAMPS = new ArrayList<>();

	static {
		try (InputStream in = VillagePieces.class.getResourceAsStream("/assets/btavillagers/village/pieces.txt")) {
			if (in != null) load(new InputStreamReader(in, StandardCharsets.UTF_8));
		} catch (Exception e) {
			throw new RuntimeException("Villagers: couldn't read the village pieces", e);
		}
	}

	static void load(Reader reader) throws Exception {
		BufferedReader r = new BufferedReader(reader);
		Piece p = null;
		int y = -1, z;
		for (String line; (line = r.readLine()) != null; ) {
			if (line.isEmpty() || line.startsWith("#")) continue;
			String[] t = line.split(" ");
			switch (t[0]) {
				case "PIECE":
					p = new Piece(t[1], t[2], Integer.parseInt(t[3]), Integer.parseInt(t[4]), Integer.parseInt(t[5]),
						Integer.parseInt(t[6]), Integer.parseInt(t[7]));
					y = -1;
					break;
				case "PAL":
					p.palette.put(t[1].charAt(0), new Spec(t[2], Integer.parseInt(t[3]), t[4], Integer.parseInt(t[5]), Integer.parseInt(t[6])));
					break;
				case "SPAWN":
					p.spawns.add(new Spawn(Integer.parseInt(t[1]), Integer.parseInt(t[2]), Integer.parseInt(t[3]), Integer.parseInt(t[4])));
					break;
				case "LAYER":                            // the next `depth` lines are this layer's rows
					y++;
					for (z = 0; z < p.depth; z++) p.layers[y][z] = r.readLine().toCharArray();
					break;
				case "END":
					listFor(p.kind).add(p);
					p = null;
					break;
				default:
					throw new IllegalStateException("Villagers: bad line in the village pieces: " + line);
			}
		}
	}

	private static List<Piece> listFor(String kind) {
		switch (kind) {
			case "centre": return CENTRES;
			case "home": return HOMES;
			case "farm": return FARMS;
			case "lamp": return LAMPS;
			default: return DECOR;
		}
	}

	public static List<Piece> all() {
		List<Piece> l = new ArrayList<>(CENTRES);
		l.addAll(HOMES); l.addAll(FARMS); l.addAll(DECOR); l.addAll(LAMPS);
		return Collections.unmodifiableList(l);
	}
}
