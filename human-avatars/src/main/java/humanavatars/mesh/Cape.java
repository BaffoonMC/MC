package humanavatars.mesh;

/**
 * A soft cape: the game's cape box cut into a cloth grid that hangs from its top edge, lies against the back at
 * first and curves away further down (bending through the angle the game would tilt it by, instead of swinging as one
 * stiff board), wraps a little round the shoulders, and ripples while the wearer moves.
 */
public final class Cape {
	private Cape() {}

	private static final int SAMPLES = 64;
	/** The furthest the cloth bends from hanging straight down (radians). */
	private static final float BEND = 1.2f;

	/** The cape's box cut into a cloth grid (no joints: the drape is worked out per frame). */
	public static RestMesh build(CubeData c) {
		MeshBuilder mb = new MeshBuilder(1.25f);
		Box base = Box.of(c), geo = base.grow(c.grow);
		mb.box(geo, (x, y, z, o) -> { o[0] = x; o[1] = y; o[2] = z; }, c, MeshBuilder.texBox(geo, base), MeshBuilder.NONE, MeshBuilder.ALL, null, null, 1);
		return mb.build(-1);
	}

	/**
	 * Drapes and places the cape.
	 *
	 * @param body   the body's bone matrix (3x4, pixels), the cape's parent
	 * @param ax     the cape's top edge on the body (the game's cape part offset), ay, az likewise
	 * @param swing  how far the game would tilt the cape out from the back (radians)
	 * @param side   its sideways lean (radians)
	 * @param ripple how much it ripples (pixels), time the clock for the ripple (ticks)
	 * @return the new end of out (eight numbers per corner: place, normal, texture)
	 */
	public static int pose(RestMesh m, float[] body, float ax, float ay, float az, float swing, float side,
	                       float ripple, float time, float[] out, int off) {
		if (m.vertexCount == 0) return off;
		float length = 0;
		for (int v = 0; v < m.vertexCount; v++) length = Math.max(length, m.pos[v * 3 + 1]);
		length = Math.max(1, length);
		// the curve of the cloth's middle, from the top edge down: its angle grows along the length
		float[] phi = new float[SAMPLES + 1], cy = new float[SAMPLES + 1], cz = new float[SAMPLES + 1];
		float ds = length / SAMPLES;
		for (int i = 0; i <= SAMPLES; i++) {
			float s = i * ds;
			// the cloth's weight keeps the end from flying up: the bend eases off towards about 70 degrees
			float raw = swing * (0.4f + 1.0f * s / length);
			phi[i] = Math.max(-0.25f, BEND * (float) Math.tanh(raw / BEND));
			if (i > 0) {
				float a = (phi[i - 1] + phi[i]) / 2;
				cy[i] = cy[i - 1] + (float) Math.cos(a) * ds;
				cz[i] = cz[i - 1] + (float) Math.sin(a) * ds;
			}
		}
		float cb = (float) Math.cos(side), sb = (float) Math.sin(side);
		for (int v = 0; v < m.vertexCount; v++) {
			float x = m.pos[v * 3], y = m.pos[v * 3 + 1], z = m.pos[v * 3 + 2];
			float nx = m.nrm[v * 3], ny = m.nrm[v * 3 + 1], nz = m.nrm[v * 3 + 2];
			// the game's turn of the cape: half a turn round (so it faces out), with the sideways lean
			float x1 = -x * cb + z * sb, z1 = -x * sb - z * cb;
			float nx1 = -nx * cb + nz * sb, nz1 = -nx * sb - nz * cb;
			float x2 = x1 * cb - y * sb, y2 = x1 * sb + y * cb, z2 = z1;
			float nx2 = nx1 * cb - ny * sb, ny2 = nx1 * sb + ny * cb, nz2 = nz1;
			// along the curve
			float s = Math.max(0, Math.min(length, y2));
			float f = s / ds;
			int i = Math.min(SAMPLES - 1, (int) f);
			float k = f - i;
			float p = phi[i] + (phi[i + 1] - phi[i]) * k;
			float py = cy[i] + (cy[i + 1] - cy[i]) * k, pz = cz[i] + (cz[i + 1] - cz[i]) * k;
			float sp = (float) Math.sin(p), cp = (float) Math.cos(p);
			float wrap = -0.7f * (x2 / 5) * (x2 / 5) * Math.max(0, 1 - s / 6);              // round the shoulders
			float wave = ripple * (float) Math.sin(2 * Math.PI * 1.1 * s / length - time * 0.35) * (s / length);
			float t = z2 + wrap + wave;
			float bx = ax + x2, by = ay + py - sp * t, bz = az + pz + cp * t;
			float mx = nx2, my = ny2 * cp - nz2 * sp, mz = ny2 * sp + nz2 * cp;
			int o = off + v * Skinner.STRIDE;
			out[o] = body[0] * bx + body[1] * by + body[2] * bz + body[3];
			out[o + 1] = body[4] * bx + body[5] * by + body[6] * bz + body[7];
			out[o + 2] = body[8] * bx + body[9] * by + body[10] * bz + body[11];
			float ox = body[0] * mx + body[1] * my + body[2] * mz, oy = body[4] * mx + body[5] * my + body[6] * mz, oz = body[8] * mx + body[9] * my + body[10] * mz;
			float l = (float) Math.sqrt(ox * ox + oy * oy + oz * oz);
			if (l > 1e-6f) { ox /= l; oy /= l; oz /= l; }
			out[o + 3] = ox; out[o + 4] = oy; out[o + 5] = oz;
			out[o + 6] = m.uv[v * 2]; out[o + 7] = m.uv[v * 2 + 1];
			out[o + 8] = 1f;
		}
		return off + m.vertexCount * Skinner.STRIDE;
	}
}
