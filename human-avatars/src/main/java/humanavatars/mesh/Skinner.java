package humanavatars.mesh;

/**
 * Bends a part's rest mesh at its joints and places it with its bone's matrix. Matrices are 3x4, row by row
 * (r00 r01 r02 tx, r10 r11 r12 ty, r20 r21 r22 tz). The output is nine numbers per corner: place, normal, texture, shade.
 */
public final class Skinner {
	/** Joint weights are kept in steps of 1/Q. */
	public static final int Q = 16;
	public static final int STRIDE = 9;

	private final float[][] cache = new float[32 * (Q + 1)][];
	private final boolean[] made = new boolean[32 * (Q + 1)];

	/** Writes m's corners, bent by the rig's angles and placed by part (and alt where it blends), from out[off]; returns the new end. */
	public int pose(RestMesh m, float[] part, float[] altPart, float[] angles, float[] out, int off) {
		if (m.vertexCount == 0) return off;
		java.util.Arrays.fill(made, 0, Math.min(made.length, m.joints.length * (Q + 1)), false);
		float[] p = new float[3], n = new float[3];
		for (int v = 0; v < m.vertexCount; v++) {
			p[0] = m.pos[v * 3]; p[1] = m.pos[v * 3 + 1]; p[2] = m.pos[v * 3 + 2];
			n[0] = m.nrm[v * 3]; n[1] = m.nrm[v * 3 + 1]; n[2] = m.nrm[v * 3 + 2];
			for (int k = 2; k >= 0; k--) {
				int j = m.jointIndex[v * 3 + k];
				int q = m.jointWeight[v * 3 + k];
				if (j < 0 || q == 0 || j >= 32) continue;
				float[] t = level(m.joints[j], j, q, angles);
				apply(t, p, n);
			}
			int o = off + v * STRIDE;
			float x = part[0] * p[0] + part[1] * p[1] + part[2] * p[2] + part[3];
			float y = part[4] * p[0] + part[5] * p[1] + part[6] * p[2] + part[7];
			float z = part[8] * p[0] + part[9] * p[1] + part[10] * p[2] + part[11];
			float nx = part[0] * n[0] + part[1] * n[1] + part[2] * n[2];
			float ny = part[4] * n[0] + part[5] * n[1] + part[6] * n[2];
			float nz = part[8] * n[0] + part[9] * n[1] + part[10] * n[2];
			int a = m.alt[v];
			if (a > 0 && altPart != null) {
				float k = (float) a / Q;
				float x2 = altPart[0] * p[0] + altPart[1] * p[1] + altPart[2] * p[2] + altPart[3];
				float y2 = altPart[4] * p[0] + altPart[5] * p[1] + altPart[6] * p[2] + altPart[7];
				float z2 = altPart[8] * p[0] + altPart[9] * p[1] + altPart[10] * p[2] + altPart[11];
				x += (x2 - x) * k; y += (y2 - y) * k; z += (z2 - z) * k;
				float nx2 = altPart[0] * n[0] + altPart[1] * n[1] + altPart[2] * n[2];
				float ny2 = altPart[4] * n[0] + altPart[5] * n[1] + altPart[6] * n[2];
				float nz2 = altPart[8] * n[0] + altPart[9] * n[1] + altPart[10] * n[2];
				nx += (nx2 - nx) * k; ny += (ny2 - ny) * k; nz += (nz2 - nz) * k;
			}
			float l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
			if (l > 1e-9f) { nx /= l; ny /= l; nz /= l; }
			out[o] = x; out[o + 1] = y; out[o + 2] = z;
			out[o + 3] = nx; out[o + 4] = ny; out[o + 5] = nz;
			out[o + 6] = m.uv[v * 2]; out[o + 7] = m.uv[v * 2 + 1];
			out[o + 8] = m.shade.length > v ? m.shade[v] : 1f;
		}
		return off + m.vertexCount * STRIDE;
	}

	private float[] level(Joint jt, int j, int q, float[] angles) {
		int key = j * (Q + 1) + q;
		if (key >= made.length) return identity();
		if (!made[key]) {
			float angle = (jt.angle >= 0 && jt.angle < angles.length ? angles[jt.angle] : 0) * jt.scale * q / Q;
			cache[key] = rotation(jt, angle);
			made[key] = true;
		}
		return cache[key];
	}

	private static float[] identity() { return new float[] {1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0}; }

	/** A turn of angle about the joint's axis through its pivot, as 3x4. */
	static float[] rotation(Joint j, float angle) {
		float c = (float) Math.cos(angle), s = (float) Math.sin(angle), t = 1 - c;
		float x = j.ax, y = j.ay, z = j.az;
		float r00 = t * x * x + c, r01 = t * x * y - s * z, r02 = t * x * z + s * y;
		float r10 = t * x * y + s * z, r11 = t * y * y + c, r12 = t * y * z - s * x;
		float r20 = t * x * z - s * y, r21 = t * y * z + s * x, r22 = t * z * z + c;
		float tx = j.px - (r00 * j.px + r01 * j.py + r02 * j.pz);
		float ty = j.py - (r10 * j.px + r11 * j.py + r12 * j.pz);
		float tz = j.pz - (r20 * j.px + r21 * j.py + r22 * j.pz);
		return new float[] {r00, r01, r02, tx, r10, r11, r12, ty, r20, r21, r22, tz};
	}

	private static void apply(float[] t, float[] p, float[] n) {
		float x = t[0] * p[0] + t[1] * p[1] + t[2] * p[2] + t[3];
		float y = t[4] * p[0] + t[5] * p[1] + t[6] * p[2] + t[7];
		float z = t[8] * p[0] + t[9] * p[1] + t[10] * p[2] + t[11];
		p[0] = x; p[1] = y; p[2] = z;
		float nx = t[0] * n[0] + t[1] * n[1] + t[2] * n[2];
		float ny = t[4] * n[0] + t[5] * n[1] + t[6] * n[2];
		float nz = t[8] * n[0] + t[9] * n[1] + t[10] * n[2];
		n[0] = nx; n[1] = ny; n[2] = nz;
	}
}
