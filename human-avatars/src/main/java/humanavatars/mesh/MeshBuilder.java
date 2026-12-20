package humanavatars.mesh;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds a body part at rest: boxes subdivided face by face, each grid point moved onto its smooth shape, given a
 * normal and the texture coordinate of the skin (or armour) face it came from, and tied to the joints that bend it.
 */
public final class MeshBuilder {
	/** Where on the source box a grid point of the geometry box takes its colour from. */
	public interface Sampler {
		/** Returns the source face to sample; writes the point to sample (source box coordinates) into out. */
		int sample(int face, float x, float y, float z, float[] out);
	}

	/** Which joints bend a point (given at its place on the smooth part, at rest), and how much. */
	public interface Weights {
		void at(float x, float y, float z, Weight w);
	}

	public static final class Weight {
		public final int[] joint = new int[3];
		public final float[] weight = new float[3];
		public float alt;
		int n;

		void clear() { n = 0; alt = 0; joint[0] = joint[1] = joint[2] = -1; weight[0] = weight[1] = weight[2] = 0; }

		/** Adds a joint, innermost (closest to the body) first. */
		public Weight add(int joint, float weight) {
			if (n < 3 && weight > 0.001f) { this.joint[n] = joint; this.weight[n] = Math.min(1, weight); n++; }
			return this;
		}
	}

	/** Maps the geometry box onto a part of the source box, axis by axis, keeping the face. */
	public static Sampler texBox(Box geo, Box tex) {
		return (face, x, y, z, out) -> {
			out[0] = tex.x0 + (x - geo.x0) / Math.max(1e-5f, geo.w()) * tex.w();
			out[1] = tex.y0 + (y - geo.y0) / Math.max(1e-5f, geo.h()) * tex.h();
			out[2] = tex.z0 + (z - geo.z0) / Math.max(1e-5f, geo.d()) * tex.d();
			return face;
		};
	}

	/** How lit a point is at rest, from its place and outward normal (1 = fully lit). */
	public interface Shade {
		float at(float x, float y, float z, float nx, float ny, float nz);
	}

	/** No shading: every corner fully lit (the smooth style as it always was). */
	public static final Shade FLAT_LIGHT = (x, y, z, nx, ny, nz) -> 1f;

	public static final int ALL = 63;
	public static final Weights NONE = (x, y, z, w) -> {};

	private final List<Joint> joints = new ArrayList<>();
	private final Floats pos = new Floats(), nrm = new Floats(), uv = new Floats(), shd = new Floats();
	/** Baked ambient occlusion for the boxes added next; set by the part being built. */
	public Shade shade = FLAT_LIGHT;
	private final Bytes jIdx = new Bytes(), jW = new Bytes(), alt = new Bytes();
	private final float step;
	private final boolean flat;

	/** @param step roughly how many pixels apart the grid lines run (smaller is smoother). */
	public MeshBuilder(float step) { this(step, false); }

	/** @param flat low-poly: evenly spaced grid lines and one flat normal per quad, so every facet shows. */
	public MeshBuilder(float step, boolean flat) { this.step = step; this.flat = flat; }

	public int joint(Joint j) { joints.add(j); return joints.size() - 1; }

	/**
	 * Adds one subdivided, shaped box.
	 *
	 * @param rot    an optional turn (3x3, rows) about pivot applied after shaping, for parts set at an angle (the thumb)
	 * @param pivot  where that turn is made
	 */
	public void box(Box geo, Shape shape, CubeData cube, Sampler sampler, Weights weights, int faces,
	                float[] rot, float[] pivot, int minSegments) {
		float[] q = new float[3], p = new float[3], a = new float[3], b = new float[3], s = new float[3], tuv = new float[2];
		Weight w = new Weight();
		for (int f = 0; f < 6; f++) {
			if ((faces & (1 << f)) == 0) continue;
			int ax = f / 2, ba = (ax + 1) % 3, ca = (ax + 2) % 3;
			boolean plus = (f & 1) == 1;
			float fixed = plus ? geo.max(ax) : geo.min(ax);
			float lb = geo.max(ba) - geo.min(ba), lc = geo.max(ca) - geo.min(ca);
			int nb = Math.max(segmentsFor(shape, ba, lb, minSegments), 1), nc = Math.max(segmentsFor(shape, ca, lc, minSegments), 1);
			float[] sb = spacing(nb, flat ? 0 : shape.roundness(ba), lb), sc = spacing(nc, flat ? 0 : shape.roundness(ca), lc);
			int gw = nb + 1, gh = nc + 1;
			float[] gp = new float[gw * gh * 3], gn = new float[gw * gh * 3], gt = new float[gw * gh * 2];
			int[] gj = new int[gw * gh * 3];
			float[] gwt = new float[gw * gh * 3], galt = new float[gw * gh];
			for (int i = 0; i <= nb; i++) {
				for (int j = 0; j <= nc; j++) {
					q[ax] = fixed;
					q[ba] = geo.min(ba) + sb[i] * lb;
					q[ca] = geo.min(ca) + sc[j] * lc;
					shape.eval(q[0], q[1], q[2], p);
					// the surface's slope across and along the face, for the normal
					float d = 0.01f;
					copy(q, s); s[ba] += d; shape.eval(s[0], s[1], s[2], a);
					copy(q, s); s[ba] -= d; shape.eval(s[0], s[1], s[2], b);
					float ux = a[0] - b[0], uy = a[1] - b[1], uz = a[2] - b[2];
					copy(q, s); s[ca] += d; shape.eval(s[0], s[1], s[2], a);
					copy(q, s); s[ca] -= d; shape.eval(s[0], s[1], s[2], b);
					float vx = a[0] - b[0], vy = a[1] - b[1], vz = a[2] - b[2];
					float nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
					float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
					float[] nominal = new float[3];
					nominal[ax] = plus ? 1 : -1;
					if (len < 1e-9f) { nx = nominal[0]; ny = nominal[1]; nz = nominal[2]; }
					else { nx /= len; ny /= len; nz /= len; }
					if (nx * nominal[0] + ny * nominal[1] + nz * nominal[2] < 0) { nx = -nx; ny = -ny; nz = -nz; }
					if (rot != null) {
						float px = p[0] - pivot[0], py = p[1] - pivot[1], pz = p[2] - pivot[2];
						p[0] = pivot[0] + rot[0] * px + rot[1] * py + rot[2] * pz;
						p[1] = pivot[1] + rot[3] * px + rot[4] * py + rot[5] * pz;
						p[2] = pivot[2] + rot[6] * px + rot[7] * py + rot[8] * pz;
						float rx = rot[0] * nx + rot[1] * ny + rot[2] * nz, ry = rot[3] * nx + rot[4] * ny + rot[5] * nz, rz = rot[6] * nx + rot[7] * ny + rot[8] * nz;
						nx = rx; ny = ry; nz = rz;
					}
					int g = i * gh + j;
					gp[g * 3] = p[0]; gp[g * 3 + 1] = p[1]; gp[g * 3 + 2] = p[2];
					gn[g * 3] = nx; gn[g * 3 + 1] = ny; gn[g * 3 + 2] = nz;
					int sf = sampler.sample(f, q[0], q[1], q[2], s);
					cube.sample(sf, s[0], s[1], s[2], tuv);
					gt[g * 2] = tuv[0]; gt[g * 2 + 1] = tuv[1];
					w.clear();
					weights.at(p[0], p[1], p[2], w);
					for (int k = 0; k < 3; k++) { gj[g * 3 + k] = w.joint[k]; gwt[g * 3 + k] = w.weight[k]; }
					galt[g] = w.alt;
				}
			}
			for (int i = 0; i < nb; i++) {
				for (int j = 0; j < nc; j++) {
					int c00 = i * gh + j, c10 = (i + 1) * gh + j, c11 = (i + 1) * gh + j + 1, c01 = i * gh + j + 1;
					int[] order = plus ? new int[] {c00, c10, c11, c01} : new int[] {c00, c01, c11, c10};
					float[] fn = flat ? facetNormal(gp, gn, c00, c10, c11, c01) : null;
					for (int g : order) {
						pos.add(gp[g * 3], gp[g * 3 + 1], gp[g * 3 + 2]);
						if (fn != null) nrm.add(fn[0], fn[1], fn[2]);
						else nrm.add(gn[g * 3], gn[g * 3 + 1], gn[g * 3 + 2]);
						shd.add(clampShade(shade.at(gp[g * 3], gp[g * 3 + 1], gp[g * 3 + 2], gn[g * 3], gn[g * 3 + 1], gn[g * 3 + 2])));
						uv.add(gt[g * 2], gt[g * 2 + 1]);
						for (int k = 0; k < 3; k++) {
							jIdx.add((byte) gj[g * 3 + k]);
							jW.add((byte) Math.round(gwt[g * 3 + k] * Skinner.Q));
						}
						alt.add((byte) Math.round(galt[g] * Skinner.Q));
					}
				}
			}
		}
	}

	/**
	 * The 3D overlay: one small block per solid pixel of the overlay texture, standing lift pixels proud of the smooth
	 * surface (and reaching sink below it, so curves leave no cracks), with side walls wherever the neighbouring
	 * pixel is see-through. Each block is a single flat colour: its pixel's.
	 *
	 * @param geo   the box on whose (shaped) surface the blocks stand
	 * @param tex   the part of the overlay box's texture spread over it (as for texBox)
	 */
	public void voxels(Box geo, Shape shape, CubeData cube, Box tex, Weights weights, int faces, Pixels px, float lift, float sink) {
		Sampler map = texBox(geo, tex);
		float[] q = new float[3], s3 = new float[3], uv = new float[2];
		int W = px.width(), H = px.height();
		Weight w = new Weight();
		for (int f = 0; f < 6; f++) {
			if ((faces & (1 << f)) == 0 || !cube.hasFace(f)) continue;
			int ax = f / 2, ba = (ax + 1) % 3, ca = (ax + 2) % 3;
			boolean plus = (f & 1) == 1;
			float fixed = plus ? geo.max(ax) : geo.min(ax);
			float lb = geo.max(ba) - geo.min(ba), lc = geo.max(ca) - geo.min(ca);
			if (lb <= 0 || lc <= 0) continue;
			// texture coordinates at three corners of the face, to see which way u and v run
			float[] c00 = faceUv(f, ax, ba, ca, fixed, geo, lb, lc, 0, 0, map, cube, q, s3, uv);
			float[] c10 = faceUv(f, ax, ba, ca, fixed, geo, lb, lc, 1, 0, map, cube, q, s3, uv);
			float[] c01 = faceUv(f, ax, ba, ca, fixed, geo, lb, lc, 0, 1, map, cube, q, s3, uv);
			boolean uAlongB = Math.abs(c10[0] - c00[0]) >= Math.abs(c01[0] - c00[0]);
			float[] sb = cuts(uAlongB ? c00[0] : c00[1], uAlongB ? c10[0] : c10[1], uAlongB ? W : H);
			float[] sc = cuts(uAlongB ? c00[1] : c00[0], uAlongB ? c01[1] : c01[0], uAlongB ? H : W);
			int nb = sb.length - 1, nc = sc.length - 1;
			// which cells are solid, and their pixels
			int[][] texel = new int[nb][nc];
			boolean[][] solid = new boolean[nb][nc];
			for (int i = 0; i < nb; i++) for (int j = 0; j < nc; j++) {
				float ms = (sb[i] + sb[i + 1]) / 2, mc = (sc[j] + sc[j + 1]) / 2;
				float[] m = faceUv(f, ax, ba, ca, fixed, geo, lb, lc, ms, mc, map, cube, q, s3, uv);
				int tx = (int) Math.floor(m[0] * W), ty = (int) Math.floor(m[1] * H);
				texel[i][j] = ty * W + tx;
				solid[i][j] = tx >= 0 && ty >= 0 && tx < W && ty < H && px.alpha(tx, ty) >= Pixels.SOLID;
			}
			// the shaped surface at every cell corner
			int gw = nb + 1, gh = nc + 1;
			float[] gp = new float[gw * gh * 3], gn = new float[gw * gh * 3];
			int[] gj = new int[gw * gh * 3];
			float[] gwt = new float[gw * gh * 3], galt = new float[gw * gh];
			float[] p = new float[3], n = new float[3];
			for (int i = 0; i <= nb; i++) for (int j = 0; j <= nc; j++) {
				q[ax] = fixed; q[ba] = geo.min(ba) + sb[i] * lb; q[ca] = geo.min(ca) + sc[j] * lc;
				surface(shape, q, ax, ba, ca, plus, p, n);
				int g = i * gh + j;
				System.arraycopy(p, 0, gp, g * 3, 3);
				System.arraycopy(n, 0, gn, g * 3, 3);
				w.clear();
				weights.at(p[0], p[1], p[2], w);
				for (int k = 0; k < 3; k++) { gj[g * 3 + k] = w.joint[k]; gwt[g * 3 + k] = w.weight[k]; }
				galt[g] = w.alt;
			}
			for (int i = 0; i < nb; i++) for (int j = 0; j < nc; j++) {
				if (!solid[i][j]) continue;
				int t = texel[i][j];
				float u = ((t % W) + 0.5f) / W, v = ((t / W) + 0.5f) / H;
				int a = i * gh + j, b = (i + 1) * gh + j, c = (i + 1) * gh + j + 1, d = i * gh + j + 1;
				// the top, lifted along the surface's normal
				int[] top = plus ? new int[] {a, b, c, d} : new int[] {a, d, c, b};
				for (int g : top) corner(gp, gn, gj, gwt, galt, g, lift, gn[g * 3], gn[g * 3 + 1], gn[g * 3 + 2], u, v);
				// walls where the neighbour is see-through or past the face's edge
				wall(i == 0 || !solid[i - 1][j], a, d, gp, gn, gj, gwt, galt, lift, sink, u, v, center(gp, a, c));
				wall(i == nb - 1 || !solid[i + 1][j], c, b, gp, gn, gj, gwt, galt, lift, sink, u, v, center(gp, a, c));
				wall(j == 0 || !solid[i][j - 1], b, a, gp, gn, gj, gwt, galt, lift, sink, u, v, center(gp, a, c));
				wall(j == nc - 1 || !solid[i][j + 1], d, c, gp, gn, gj, gwt, galt, lift, sink, u, v, center(gp, a, c));
			}
		}
	}

	/** One normal for a whole quad (from its diagonals), turned to face the same way as its smooth normals. */
	private static float[] facetNormal(float[] gp, float[] gn, int a, int b, int c, int d) {
		float px = gp[c * 3] - gp[a * 3], py = gp[c * 3 + 1] - gp[a * 3 + 1], pz = gp[c * 3 + 2] - gp[a * 3 + 2];
		float qx = gp[d * 3] - gp[b * 3], qy = gp[d * 3 + 1] - gp[b * 3 + 1], qz = gp[d * 3 + 2] - gp[b * 3 + 2];
		float nx = py * qz - pz * qy, ny = pz * qx - px * qz, nz = px * qy - py * qx;
		float sx = gn[a * 3] + gn[b * 3] + gn[c * 3] + gn[d * 3];
		float sy = gn[a * 3 + 1] + gn[b * 3 + 1] + gn[c * 3 + 1] + gn[d * 3 + 1];
		float sz = gn[a * 3 + 2] + gn[b * 3 + 2] + gn[c * 3 + 2] + gn[d * 3 + 2];
		float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
		if (len < 1e-9f) {
			float l2 = (float) Math.sqrt(sx * sx + sy * sy + sz * sz);
			return l2 < 1e-9f ? new float[] {0, 1, 0} : new float[] {sx / l2, sy / l2, sz / l2};
		}
		nx /= len; ny /= len; nz /= len;
		if (nx * sx + ny * sy + nz * sz < 0) { nx = -nx; ny = -ny; nz = -nz; }
		return new float[] {nx, ny, nz};
	}

	private static float[] center(float[] gp, int a, int c) {
		return new float[] {(gp[a * 3] + gp[c * 3]) / 2, (gp[a * 3 + 1] + gp[c * 3 + 1]) / 2, (gp[a * 3 + 2] + gp[c * 3 + 2]) / 2};
	}

	/** A side wall of a block along the edge from corner e0 to e1, facing away from the block's centre. */
	private void wall(boolean open, int e0, int e1, float[] gp, float[] gn, int[] gj, float[] gwt, float[] galt,
	                  float lift, float sink, float u, float v, float[] mid) {
		if (!open) return;
		float ex = (gp[e0 * 3] + gp[e1 * 3]) / 2 - mid[0], ey = (gp[e0 * 3 + 1] + gp[e1 * 3 + 1]) / 2 - mid[1], ez = (gp[e0 * 3 + 2] + gp[e1 * 3 + 2]) / 2 - mid[2];
		float nx = (gn[e0 * 3] + gn[e1 * 3]) / 2, ny = (gn[e0 * 3 + 1] + gn[e1 * 3 + 1]) / 2, nz = (gn[e0 * 3 + 2] + gn[e1 * 3 + 2]) / 2;
		float dot = ex * nx + ey * ny + ez * nz;
		ex -= nx * dot; ey -= ny * dot; ez -= nz * dot;
		float l = (float) Math.sqrt(ex * ex + ey * ey + ez * ez);
		if (l < 1e-6f) return;
		ex /= l; ey /= l; ez /= l;
		// bottom e0, bottom e1, top e1, top e0, turned to face outwards
		float ax = gp[e1 * 3] - gp[e0 * 3], ay = gp[e1 * 3 + 1] - gp[e0 * 3 + 1], az = gp[e1 * 3 + 2] - gp[e0 * 3 + 2];
		float cx = ay * nz - az * ny, cy = az * nx - ax * nz, cz = ax * ny - ay * nx;      // along the edge x up
		boolean flip = cx * ex + cy * ey + cz * ez < 0;
		int[] order = flip ? new int[] {e1, e0, e0, e1} : new int[] {e0, e1, e1, e0};
		float[] h = flip ? new float[] {-sink, -sink, lift, lift} : new float[] {-sink, -sink, lift, lift};
		for (int k = 0; k < 4; k++) corner(gp, gn, gj, gwt, galt, order[k], h[k], ex, ey, ez, u, v);
	}

	private void corner(float[] gp, float[] gn, int[] gj, float[] gwt, float[] galt, int g, float h,
	                    float nx, float ny, float nz, float u, float v) {
		pos.add(gp[g * 3] + gn[g * 3] * h, gp[g * 3 + 1] + gn[g * 3 + 1] * h, gp[g * 3 + 2] + gn[g * 3 + 2] * h);
		nrm.add(nx, ny, nz);
		shd.add(clampShade(shade.at(gp[g * 3], gp[g * 3 + 1], gp[g * 3 + 2], nx, ny, nz)));
		uv.add(u, v);
		for (int k = 0; k < 3; k++) {
			jIdx.add((byte) gj[g * 3 + k]);
			jW.add((byte) Math.round(gwt[g * 3 + k] * Skinner.Q));
		}
		alt.add((byte) Math.round(galt[g] * Skinner.Q));
	}

	/** Positions along a face (0..1) where pixel edges fall, from texture coordinate a (at 0) to b (at 1), size pixels across. */
	private static float[] cuts(float a, float b, int size) {
		java.util.ArrayList<Float> list = new java.util.ArrayList<>();
		list.add(0f);
		float pa = a * size, pb = b * size;
		if (Math.abs(pb - pa) > 1e-5f) {
			int lo = (int) Math.floor(Math.min(pa, pb)) + 1, hi = (int) Math.ceil(Math.max(pa, pb)) - 1;
			for (int k = lo; k <= hi; k++) {
				float t = (k - pa) / (pb - pa);
				if (t > 1e-3f && t < 1 - 1e-3f) list.add(t);
			}
		}
		list.add(1f);
		java.util.Collections.sort(list);
		float[] r = new float[list.size()];
		for (int i = 0; i < r.length; i++) r[i] = list.get(i);
		return r;
	}

	private static float[] faceUv(int f, int ax, int ba, int ca, float fixed, Box geo, float lb, float lc, float s, float t,
	                              Sampler map, CubeData cube, float[] q, float[] s3, float[] uv) {
		q[ax] = fixed; q[ba] = geo.min(ba) + s * lb; q[ca] = geo.min(ca) + t * lc;
		int sf = map.sample(f, q[0], q[1], q[2], s3);
		cube.uvRaw(sf, s3[0], s3[1], s3[2], uv);
		return new float[] {uv[0], uv[1]};
	}

	/** The shaped surface point and its outward normal for a point q on the box face. */
	private static void surface(Shape shape, float[] q, int ax, int ba, int ca, boolean plus, float[] p, float[] n) {
		float[] s = new float[3], a = new float[3], b = new float[3];
		shape.eval(q[0], q[1], q[2], p);
		float d = 0.01f;
		copy(q, s); s[ba] += d; shape.eval(s[0], s[1], s[2], a);
		copy(q, s); s[ba] -= d; shape.eval(s[0], s[1], s[2], b);
		float ux = a[0] - b[0], uy = a[1] - b[1], uz = a[2] - b[2];
		copy(q, s); s[ca] += d; shape.eval(s[0], s[1], s[2], a);
		copy(q, s); s[ca] -= d; shape.eval(s[0], s[1], s[2], b);
		float vx = a[0] - b[0], vy = a[1] - b[1], vz = a[2] - b[2];
		float nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
		float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
		float[] nominal = new float[3];
		nominal[ax] = plus ? 1 : -1;
		if (len < 1e-9f) { n[0] = nominal[0]; n[1] = nominal[1]; n[2] = nominal[2]; return; }
		nx /= len; ny /= len; nz /= len;
		if (nx * nominal[0] + ny * nominal[1] + nz * nominal[2] < 0) { nx = -nx; ny = -ny; nz = -nz; }
		n[0] = nx; n[1] = ny; n[2] = nz;
	}

	private int segmentsFor(Shape shape, int axis, float length, int min) {
		int n = (int) Math.ceil(length / step - 1e-3);
		if (shape.roundness(axis) > 0.25f) n = Math.max(n, 3);
		return Math.max(min, n);
	}

	/** Grid line positions 0..1, closer together near the edges when the shape is rounded there. */
	private static float[] spacing(int n, float round, float length) {
		float[] s = new float[n + 1];
		float k = length <= 0 ? 0 : Math.min(1, 2.2f * round / length) * 0.85f;
		for (int i = 0; i <= n; i++) {
			float t = (float) i / n;
			float c = (float) (0.5 - 0.5 * Math.cos(Math.PI * t));
			s[i] = t + (c - t) * k;
		}
		return s;
	}

	private static float clampShade(float v) { return Math.max(0.35f, Math.min(1f, v)); }

	private static void copy(float[] a, float[] b) { b[0] = a[0]; b[1] = a[1]; b[2] = a[2]; }

	public RestMesh build(int altBone) {
		return new RestMesh(pos.array(), nrm.array(), uv.array(), shd.array(), jIdx.array(), jW.array(), alt.array(),
			joints.toArray(new Joint[0]), altBone);
	}

	public boolean isEmpty() { return pos.size == 0; }

	static final class Floats {
		float[] a = new float[1024]; int size;
		void add(float x) { if (size == a.length) a = java.util.Arrays.copyOf(a, size * 2); a[size++] = x; }
		void add(float x, float y) { add(x); add(y); }
		void add(float x, float y, float z) { add(x); add(y); add(z); }
		float[] array() { return java.util.Arrays.copyOf(a, size); }
	}

	static final class Bytes {
		byte[] a = new byte[1024]; int size;
		void add(byte x) { if (size == a.length) a = java.util.Arrays.copyOf(a, size * 2); a[size++] = x; }
		byte[] array() { return java.util.Arrays.copyOf(a, size); }
	}
}
