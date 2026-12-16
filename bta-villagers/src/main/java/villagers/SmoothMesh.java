package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.useless.dragonfly.data.entity.mojang.Cube;
import org.useless.dragonfly.data.entity.mojang.Face;
import org.useless.dragonfly.models.entity.mojang.StaticEntityModelMojang.TessellatorEntity;

import java.nio.ByteBuffer;

/**
 * The mesh work behind SmoothEntityModel: reading back the quads the game wrote for a bone's boxes, and writing each
 * box again subdivided and shaped - a rounded box, or a sphere, cone, bevelled cube or cylinder - with normals that
 * follow the surface. (Its own class, so it can be tried out without a model, or a screen.)
 */
@Environment(EnvType.CLIENT)
public final class SmoothMesh {
	private SmoothMesh() {}
	public static final int ROUNDED = 0, SPHERE = 1, CONE = 2, BEVEL = 3, CYLINDER = 4;
	private static final int VS = 27, N = 8;

	/** Reads back the quads written since p0 (vertex count c0 then), and writes them again, smooth. */
	static void rebuild(TessellatorEntity t, int p0, int c0, Cube[] cubes, int mode) {
		ByteBuffer d = t.data;
		int n = (d.position() - p0) / VS;
		if (n < 6) return;
		float[] P = new float[n * 3], UV = new float[n * 2]; byte[] NR = new byte[n * 3];
		for (int i = 0; i < n; i++) {
			int b = p0 + i * VS;
			P[i * 3] = d.getFloat(b); P[i * 3 + 1] = d.getFloat(b + 4); P[i * 3 + 2] = d.getFloat(b + 8);
			UV[i * 2] = d.getFloat(b + 12); UV[i * 2 + 1] = d.getFloat(b + 16);
			NR[i * 3] = d.get(b + 20); NR[i * 3 + 1] = d.get(b + 21); NR[i * 3 + 2] = d.get(b + 22);
		}
		d.position(p0); t.vertexCount = c0;
		int quads = n / 6, q = 0;
		for (int ci = 0; cubes != null && ci < cubes.length && q < quads; ci++) {
			int faces = 0;
			for (Face f : cubes[ci].faces) if (f != null) faces++;
			int qn = Math.min(faces, quads - q);
			cube(t, P, UV, NR, q, qn, mode);
			q += qn;
		}
		if (q < quads) cube(t, P, UV, NR, q, quads - q, mode);           // anything left over: as one more box
	}

	/** One box's quads (from quad q0, qn of them): find its bounds, then write each face subdivided and shaped. */
	private static void cube(TessellatorEntity t, float[] P, float[] UV, byte[] NR, int q0, int qn, int mode) {
		if (qn <= 0) return;
		double[] lo = {1e9, 1e9, 1e9}, hi = {-1e9, -1e9, -1e9};
		for (int q = q0; q < q0 + qn; q++)
			for (int k = 0; k < 6; k++) {
				int v = q * 6 + k;
				for (int a = 0; a < 3; a++) { lo[a] = Math.min(lo[a], P[v * 3 + a]); hi[a] = Math.max(hi[a], P[v * 3 + a]); }
			}
		double[] c = new double[3], h = new double[3];
		for (int a = 0; a < 3; a++) { c[a] = (lo[a] + hi[a]) * 0.5; h[a] = Math.max(1e-6, (hi[a] - lo[a]) * 0.5); }
		// which way the game's normals point, axis by axis, against the box's own outward directions
		double[] flip = {1, 1, 1};
		for (int q = q0; q < q0 + qn; q++) {
			int v = q * 6;
			for (int a = 0; a < 3; a++) {
				int nb = NR[v * 3 + a];
				if (Math.abs(nb) < 64) continue;
				double fc = (P[v * 3 + a] + P[(v + 2) * 3 + a]) * 0.5 - c[a];
				if (Math.abs(fc) > h[a] * 0.5) flip[a] = Math.signum(nb) * Math.signum(fc);
			}
		}
		double hmin = Math.min(h[0], Math.min(h[1], h[2]));
		double r = mode == BEVEL ? hmin * 0.22 : hmin * 0.62;
		double[] o = new double[3], nn = new double[3];
		for (int q = q0; q < q0 + qn; q++) {
			int[] cv = {q * 6, q * 6 + 1, q * 6 + 2, q * 6 + 5};              // its corners, in the order written
			// degenerate (a flat plane, a hair-thin box): keep it as it was
			boolean flat = h[0] < 1e-4 || h[1] < 1e-4 || h[2] < 1e-4;
			int steps = flat ? 1 : N;
			for (int i = 0; i < steps; i++)
				for (int j = 0; j < steps; j++) {
					double[][] st = {{(double) i / steps, (double) j / steps}, {(double) (i + 1) / steps, (double) j / steps},
						{(double) (i + 1) / steps, (double) (j + 1) / steps}, {(double) i / steps, (double) (j + 1) / steps}};
					for (double[] s : st) {
						double u = s[0], w = s[1];
						double a0 = (1 - u) * (1 - w), a1 = u * (1 - w), a2 = u * w, a3 = (1 - u) * w;
						double[] p = new double[3];
						for (int a = 0; a < 3; a++) p[a] = P[cv[0] * 3 + a] * a0 + P[cv[1] * 3 + a] * a1 + P[cv[2] * 3 + a] * a2 + P[cv[3] * 3 + a] * a3;
						double tu = UV[cv[0] * 2] * a0 + UV[cv[1] * 2] * a1 + UV[cv[2] * 2] * a2 + UV[cv[3] * 2] * a3;
						double tv = UV[cv[0] * 2 + 1] * a0 + UV[cv[1] * 2 + 1] * a1 + UV[cv[2] * 2 + 1] * a2 + UV[cv[3] * 2 + 1] * a3;
						if (flat) { o[0] = p[0]; o[1] = p[1]; o[2] = p[2]; nn[0] = NR[cv[0] * 3] / 127.0; nn[1] = NR[cv[0] * 3 + 1] / 127.0; nn[2] = NR[cv[0] * 3 + 2] / 127.0; t.setNormal(nn[0], nn[1], nn[2]); }
						else { shape(mode, p, c, h, r, o, nn); t.setNormal(nn[0] * flip[0], nn[1] * flip[1], nn[2] * flip[2]); }
						t.addVertexWithUV(o[0], o[1], o[2], tu, tv);
					}
				}
		}
	}

	/** Where a point on the box's surface goes, and which way it faces there. */
	static void shape(int mode, double[] p, double[] c, double[] h, double r, double[] out, double[] n) {
		double x = (p[0] - c[0]) / h[0], y = (p[1] - c[1]) / h[1], z = (p[2] - c[2]) / h[2];   // -1..1 on the box
		if (mode == SPHERE) {
			double l = Math.sqrt(x * x + y * y + z * z);
			n[0] = x / l; n[1] = y / l; n[2] = z / l;
			double R = Math.min(h[0], Math.min(h[1], h[2]));
			out[0] = c[0] + n[0] * R; out[1] = c[1] + n[1] * R; out[2] = c[2] + n[2] * R;
			return;
		}
		if (mode == CYLINDER || mode == CONE) {                        // round in x/z, straight up y (the box's y is its height)
			double dx = x * Math.sqrt(Math.max(0, 1 - z * z / 2)), dz = z * Math.sqrt(Math.max(0, 1 - x * x / 2));
			double k = mode == CONE ? (1 - y) * 0.5 : 1.0;             // a cone narrows to a point at the top
			out[0] = c[0] + dx * h[0] * k; out[1] = p[1]; out[2] = c[2] + dz * h[2] * k;
			boolean cap = Math.abs(y) > 0.999 && (Math.abs(x) < 0.999 && Math.abs(z) < 0.999);
			if (cap) { n[0] = 0; n[1] = Math.signum(y); n[2] = 0; return; }
			double l = Math.sqrt(dx * dx + dz * dz) + 1e-9, up = mode == CONE ? 0.45 : 0.0;
			n[0] = dx / l; n[1] = up; n[2] = dz / l;
			double m = Math.sqrt(n[0] * n[0] + n[1] * n[1] + n[2] * n[2]); n[0] /= m; n[1] /= m; n[2] /= m;
			return;
		}
		// a rounded box: pulled in to a box r smaller, then pushed back out r along the way it was
		double[] inner = new double[3], dd = new double[3];
		for (int a = 0; a < 3; a++) {
			double lim = Math.max(0, h[a] - r);
			inner[a] = Math.max(c[a] - lim, Math.min(c[a] + lim, p[a]));
			dd[a] = p[a] - inner[a];
		}
		double l = Math.sqrt(dd[0] * dd[0] + dd[1] * dd[1] + dd[2] * dd[2]);
		if (l < 1e-9) { out[0] = p[0]; out[1] = p[1]; out[2] = p[2]; n[0] = 0; n[1] = 1; n[2] = 0; return; }
		for (int a = 0; a < 3; a++) { n[a] = dd[a] / l; out[a] = inner[a] + n[a] * r; }
	}
}
