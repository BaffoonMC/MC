package humanavatars.mesh;

/**
 * Where a point on a box's surface ends up on a smooth body part. The box is subdivided face by face and every
 * grid point is moved through this, so each face keeps its own texture and the faces still meet along their edges.
 */
public interface Shape {
	/** Moves x, y, z (on the box) to its place on the smooth surface, written to out[0..2]. */
	void eval(float x, float y, float z, float[] out);

	/** How rounded the shape is along an axis (0 x, 1 y, 2 z): used to put more grid lines where it curves. */
	default float roundness(int axis) { return 0; }

	/** Cosine ease between 0 and 1. */
	static float ease(float t) {
		t = Math.max(0, Math.min(1, t));
		return (float) (0.5 - 0.5 * Math.cos(Math.PI * t));
	}

	static float smoothstep(float a, float b, float x) {
		if (a == b) return x < a ? 0 : 1;
		float t = Math.max(0, Math.min(1, (x - a) / (b - a)));
		return t * t * (3 - 2 * t);
	}

	/**
	 * A box with rounded edges (each axis with its own radius, top and bottom apart), then narrowed or widened
	 * along its height by a profile: how much of its width and of its front and back depth each height keeps.
	 */
	/** How much rounder every RoundBox is made while a mesh of another look is being built (1 = as designed). */
	float[] ROUND_SCALE = {1f};
	/** The same for the top and bottom rounding (along the part's length). */
	float[] ROUND_SCALE_Y = {1f};
	/** How much of each RoundBox's narrowing profile is kept (1 = all of it, 0 = straight sides). */
	float[] PROFILE_MIX = {1f};

	final class RoundBox implements Shape {
		final float x0, y0, z0, x1, y1, z1, rx, ryTop, ryBot, rz;
		final float[] profile;     // t, width, front depth, back depth; t runs 0 at the top to 1 at the bottom
		final float cx, cz;        // the axis the profile narrows towards

		public RoundBox(Box b, float rx, float ryTop, float ryBot, float rz, float... profile) {
			this.x0 = b.x0; this.y0 = b.y0; this.z0 = b.z0; this.x1 = b.x1; this.y1 = b.y1; this.z1 = b.z1;
			float hx = (x1 - x0) / 2, hy = (y1 - y0) / 2, hz = (z1 - z0) / 2;
			float k = ROUND_SCALE[0];
			float ky = ROUND_SCALE_Y[0];
			rx *= k; rz *= k; ryTop *= ky; ryBot *= ky;
			this.rx = Math.max(0.001f, Math.min(rx, hx));
			this.rz = Math.max(0.001f, Math.min(rz, hz));
			float ry = Math.max(0.002f, ryTop + ryBot);
			float scale = ry > 2 * hy ? 2 * hy / ry : 1;
			this.ryTop = Math.max(0.001f, ryTop * scale);
			this.ryBot = Math.max(0.001f, ryBot * scale);
			this.profile = profile.length >= 8 ? profile : new float[] {0, 1, 1, 1, 1, 1, 1, 1};
			this.cx = (x0 + x1) / 2; this.cz = (z0 + z1) / 2;
		}

		@Override
		public float roundness(int axis) {
			return axis == 0 ? rx : axis == 1 ? Math.max(ryTop, ryBot) : rz;
		}

		@Override
		public void eval(float x, float y, float z, float[] out) {
			float ix = Math.max(x0 + rx, Math.min(x1 - rx, x));
			float iy = Math.max(y0 + ryTop, Math.min(y1 - ryBot, y));
			float iz = Math.max(z0 + rz, Math.min(z1 - rz, z));
			float ry = y < iy ? ryTop : ryBot;
			float dx = (x - ix) / rx, dy = (y - iy) / ry, dz = (z - iz) / rz;
			float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
			float px = x, py = y, pz = z;
			if (len > 1e-6f) {
				px = ix + dx / len * rx;
				py = iy + dy / len * ry;
				pz = iz + dz / len * rz;
			}
			float t = (py - y0) / Math.max(1e-4f, y1 - y0);
			float[] s = Profile.at(profile, t);
			float mix = PROFILE_MIX[0];
			float sw = 1 + (s[0] - 1) * mix, sf = 1 + (s[1] - 1) * mix, sb = 1 + (s[2] - 1) * mix;
			out[0] = cx + (px - cx) * sw;
			out[1] = py;
			out[2] = cz + (pz - cz) * (pz < cz ? sf : sb);
		}
	}

	/** Piecewise smooth profiles: rows of t, width, front depth, back depth. */
	final class Profile {
		private static final ThreadLocal<float[]> OUT = ThreadLocal.withInitial(() -> new float[3]);

		static float[] at(float[] p, float t) {
			float[] o = OUT.get();
			int n = p.length / 4;
			if (t <= p[0]) { o[0] = p[1]; o[1] = p[2]; o[2] = p[3]; return o; }
			for (int i = 0; i < n - 1; i++) {
				float ta = p[i * 4], tb = p[(i + 1) * 4];
				if (t <= tb) {
					float k = ease((t - ta) / Math.max(1e-5f, tb - ta));
					for (int c = 0; c < 3; c++) o[c] = p[i * 4 + 1 + c] + (p[(i + 1) * 4 + 1 + c] - p[i * 4 + 1 + c]) * k;
					return o;
				}
			}
			o[0] = p[(n - 1) * 4 + 1]; o[1] = p[(n - 1) * 4 + 2]; o[2] = p[(n - 1) * 4 + 3];
			return o;
		}
	}

	/** A foot: a rounded block whose top slopes down from the ankle to the toes, broadest across the ball. */
	final class Foot implements Shape {
		final RoundBox box;
		final float y1, zHeel, zToe, zSlope, toeHeight, cx;

		/** zToe is the front (lowest z), zSlope where the top starts to slope, toeHeight what is left of the height at the toes. */
		public Foot(Box b, float rx, float ryTop, float ryBot, float rz, float zSlope, float toeHeight) {
			this.box = new RoundBox(b, rx, ryTop, ryBot, rz);
			this.y1 = b.y1; this.zToe = b.z0; this.zHeel = b.z1; this.zSlope = zSlope; this.toeHeight = toeHeight;
			this.cx = (b.x0 + b.x1) / 2;
		}

		@Override
		public float roundness(int axis) { return box.roundness(axis); }

		@Override
		public void eval(float x, float y, float z, float[] out) {
			box.eval(x, y, z, out);
			float k = ease((zSlope - out[2]) / Math.max(1e-4f, zSlope - zToe));     // 0 behind the slope, 1 at the toes
			float h = 1 - (1 - toeHeight) * k;
			out[1] = y1 - (y1 - out[1]) * h;
			float along = (zHeel - out[2]) / Math.max(1e-4f, zHeel - zToe);       // 0 heel, 1 toe
			float w = along < 0.62f ? 0.9f + 0.14f * ease(along / 0.62f) : 1.04f - 0.1f * ease((along - 0.62f) / 0.38f);
			out[0] = cx + (out[0] - cx) * w;
		}
	}
}
