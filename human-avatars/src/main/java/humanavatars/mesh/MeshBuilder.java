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

	public static final int ALL = 63;
	public static final Weights NONE = (x, y, z, w) -> {};

	private final List<Joint> joints = new ArrayList<>();
	private final Floats pos = new Floats(), nrm = new Floats(), uv = new Floats();
	private final Bytes jIdx = new Bytes(), jW = new Bytes(), alt = new Bytes();
	private final float step;

	/** @param step roughly how many pixels apart the grid lines run (smaller is smoother). */
	public MeshBuilder(float step) { this.step = step; }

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
			float[] sb = spacing(nb, shape.roundness(ba), lb), sc = spacing(nc, shape.roundness(ca), lc);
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
					for (int g : order) {
						pos.add(gp[g * 3], gp[g * 3 + 1], gp[g * 3 + 2]);
						nrm.add(gn[g * 3], gn[g * 3 + 1], gn[g * 3 + 2]);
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

	private static void copy(float[] a, float[] b) { b[0] = a[0]; b[1] = a[1]; b[2] = a[2]; }

	public RestMesh build(int altBone) {
		return new RestMesh(pos.array(), nrm.array(), uv.array(), jIdx.array(), jW.array(), alt.array(),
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
