package humanavatars.mesh;

/**
 * One box of a model and how each of its six faces sits on the texture, read from the box's own polygons, so a
 * point anywhere on (or past) a face can be given the texture coordinate the game would give it. This is what lets
 * a smooth body, hands and feet take their colours from a skin, a skin's outer layer or a piece of armour alike.
 *
 * Coordinates are the model's own: pixels, y pointing down, the front at -z.
 */
public final class CubeData {
	public static final int NX = 0, PX = 1, NY = 2, PY = 3, NZ = 4, PZ = 5;     // NY is the top, PY the bottom

	/** The box as it was built, before any inflation. */
	public final float x0, y0, z0, x1, y1, z1;
	/** How far the drawn faces stand out from that box (0 for a skin, 0.25 or 0.5 for its outer layer, more for armour). */
	public final float grow;
	private final float gx, gy, gz;                    // the same, per axis
	private final float[] map = new float[6 * 8];      // per face: u = a + b*x + c*y + d*z, v = e + f*x + g*y + h*z
	private final float[] rect = new float[6 * 4];     // per face: the texture rectangle, a hair inside its edges
	private final boolean[] has = new boolean[6];

	/**
	 * @param polys one entry per drawn face: its four corners as x, y, z, u, v (20 numbers), in the order the game
	 *              keeps them. u and v are 0..1 across the texture.
	 */
	public CubeData(float x0, float y0, float z0, float x1, float y1, float z1, float[][] polys) {
		this.x0 = Math.min(x0, x1); this.x1 = Math.max(x0, x1);
		this.y0 = Math.min(y0, y1); this.y1 = Math.max(y0, y1);
		this.z0 = Math.min(z0, z1); this.z1 = Math.max(z0, z1);
		float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, minZ = Float.MAX_VALUE;
		float maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE, maxZ = -Float.MAX_VALUE;
		for (float[] p : polys) {
			for (int k = 0; k < 4; k++) {
				minX = Math.min(minX, p[k * 5]); maxX = Math.max(maxX, p[k * 5]);
				minY = Math.min(minY, p[k * 5 + 1]); maxY = Math.max(maxY, p[k * 5 + 1]);
				minZ = Math.min(minZ, p[k * 5 + 2]); maxZ = Math.max(maxZ, p[k * 5 + 2]);
			}
		}
		if (polys.length == 0) { minX = this.x0; maxX = this.x1; minY = this.y0; maxY = this.y1; minZ = this.z0; maxZ = this.z1; }
		this.gx = Math.max(0, ((this.x0 - minX) + (maxX - this.x1)) / 2);
		this.gy = Math.max(0, ((this.y0 - minY) + (maxY - this.y1)) / 2);
		this.gz = Math.max(0, ((this.z0 - minZ) + (maxZ - this.z1)) / 2);
		this.grow = (gx + gy + gz) / 3;
		float cx = (minX + maxX) / 2, cy = (minY + maxY) / 2, cz = (minZ + maxZ) / 2;
		for (float[] p : polys) fit(p, cx, cy, cz);
	}

	public boolean hasFace(int face) { return has[face]; }
	public boolean empty() { for (boolean b : has) if (b) return false; return true; }
	public float width() { return x1 - x0; }
	public float height() { return y1 - y0; }
	public float depth() { return z1 - z0; }

	private void fit(float[] p, float cx, float cy, float cz) {
		int axis = -1;
		for (int a = 0; a < 3 && axis < 0; a++) {
			float c = p[a];
			boolean same = true;
			for (int k = 1; k < 4; k++) if (Math.abs(p[k * 5 + a] - c) > 1e-4f) { same = false; break; }
			if (same) axis = a;
		}
		if (axis < 0) return;
		float centre = axis == 0 ? cx : axis == 1 ? cy : cz;
		int face = axis * 2 + (p[axis] > centre ? 1 : 0);
		int b = (axis + 1) % 3, c = (axis + 2) % 3;
		// corner 0, and the corners that differ from it along b only and along c only
		int kb = -1, kc = -1;
		for (int k = 1; k < 4; k++) {
			boolean db = Math.abs(p[k * 5 + b] - p[b]) > 1e-4f, dc = Math.abs(p[k * 5 + c] - p[c]) > 1e-4f;
			if (db && !dc) kb = k;
			if (dc && !db) kc = k;
		}
		if (kb < 0 || kc < 0) return;                        // a face with no area
		float[] m = new float[8];
		for (int w = 0; w < 2; w++) {                        // w = 0: u, 1: v
			float t0 = p[3 + w], tb = p[kb * 5 + 3 + w], tc = p[kc * 5 + 3 + w];
			float sb = (tb - t0) / (p[kb * 5 + b] - p[b]);
			float sc = (tc - t0) / (p[kc * 5 + c] - p[c]);
			float[] k3 = new float[3];
			k3[b] = sb; k3[c] = sc;
			m[w * 4] = t0 - sb * p[b] - sc * p[c];
			m[w * 4 + 1] = k3[0]; m[w * 4 + 2] = k3[1]; m[w * 4 + 3] = k3[2];
		}
		System.arraycopy(m, 0, map, face * 8, 8);
		float u0 = Float.MAX_VALUE, v0 = Float.MAX_VALUE, u1 = -Float.MAX_VALUE, v1 = -Float.MAX_VALUE;
		for (int k = 0; k < 4; k++) {
			u0 = Math.min(u0, p[k * 5 + 3]); u1 = Math.max(u1, p[k * 5 + 3]);
			v0 = Math.min(v0, p[k * 5 + 4]); v1 = Math.max(v1, p[k * 5 + 4]);
		}
		float iu = Math.min(0.0004f, (u1 - u0) / 4), iv = Math.min(0.0004f, (v1 - v0) / 4);
		rect[face * 4] = u0 + iu; rect[face * 4 + 1] = v0 + iv; rect[face * 4 + 2] = u1 - iu; rect[face * 4 + 3] = v1 - iv;
		has[face] = true;
	}

	/**
	 * The texture coordinate of the point x, y, z (given against the box before inflation) on the given face. A
	 * point past the face's edges takes the colour at the nearest edge, which is how new parts, like fingers and
	 * the front of a foot, are filled from the pixels next to them.
	 */
	public void sample(int face, float x, float y, float z, float[] uv) {
		if (!has[face]) face = fallback(face);
		if (face < 0) { uv[0] = 0; uv[1] = 0; return; }
		// to the inflated box the polygons were drawn on
		float hx = (x1 - x0) / 2, hy = (y1 - y0) / 2, hz = (z1 - z0) / 2;
		float mx = (x0 + x1) / 2, my = (y0 + y1) / 2, mz = (z0 + z1) / 2;
		float px = hx > 0 ? mx + (x - mx) * (hx + gx) / hx : x;
		float py = hy > 0 ? my + (y - my) * (hy + gy) / hy : y;
		float pz = hz > 0 ? mz + (z - mz) * (hz + gz) / hz : z;
		int o = face * 8;
		float u = map[o] + map[o + 1] * px + map[o + 2] * py + map[o + 3] * pz;
		float v = map[o + 4] + map[o + 5] * px + map[o + 6] * py + map[o + 7] * pz;
		int r = face * 4;
		uv[0] = Math.max(rect[r], Math.min(rect[r + 2], u));
		uv[1] = Math.max(rect[r + 1], Math.min(rect[r + 3], v));
	}

	/** The texture coordinate of a point on a face, without keeping it inside the face (for finding pixel edges). */
	public void uvRaw(int face, float x, float y, float z, float[] uv) {
		float hx = (x1 - x0) / 2, hy = (y1 - y0) / 2, hz = (z1 - z0) / 2;
		float mx = (x0 + x1) / 2, my = (y0 + y1) / 2, mz = (z0 + z1) / 2;
		float px = hx > 0 ? mx + (x - mx) * (hx + gx) / hx : x;
		float py = hy > 0 ? my + (y - my) * (hy + gy) / hy : y;
		float pz = hz > 0 ? mz + (z - mz) * (hz + gz) / hz : z;
		int o = face * 8;
		uv[0] = map[o] + map[o + 1] * px + map[o + 2] * py + map[o + 3] * pz;
		uv[1] = map[o + 4] + map[o + 5] * px + map[o + 6] * py + map[o + 7] * pz;
	}

	private int fallback(int face) {
		int opposite = face ^ 1;
		if (has[opposite]) return opposite;
		for (int f = 0; f < 6; f++) if (has[f]) return f;
		return -1;
	}
}
