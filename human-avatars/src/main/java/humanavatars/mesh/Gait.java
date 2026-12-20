package humanavatars.mesh;

import static humanavatars.mesh.Shape.smoothstep;

/**
 * The human touches on top of the game's own animation: knees that lift the foot through each stride, a heel strike
 * and a toe-off, elbows that bend with the swing (more when running), hands that close round what they hold, a
 * torso that turns against the arms, and hips that sink so the standing foot stays on the ground.
 * Everything here is worked out from the render state alone, so the body, the armour and the item in the hand all
 * agree without any of them keeping state.
 */
public final class Gait {
	private Gait() {}

	public static final class In {
		public float walkPos, walkSpeed, age, swing, swimAmount;
		public boolean crouching, passenger, fallFlying, sleeping, sprinting, onGround = true;
		/** An arm in an aiming, blocking or other set pose: kept straight, as the game poses it. */
		public boolean rightSet, leftSet;
		public boolean rightHolding, leftHolding;
		public boolean rightSwinging, leftSwinging;
		/** The game's leg poses after its own animation: x, y, z, xRot, yRot, zRot. */
		public final float[] legR = new float[6], legL = new float[6];
	}

	public static final class Out {
		public final float[] angles = new float[Angles.COUNT];
		/** How far to lower the whole body (pixels), how far to turn the torso (radians), and the share of the arm swing to take back. */
		public float drop, twist, armSwingCut;
		/** When legs is set, the leg swing to use instead of the game's: hip angles (forward is negative). */
		public boolean legs;
		public float hipR, hipL;
		/** A forward lean of the torso (radians), and how far back that moves the hips (pixels). */
		public float lean, leanShift;
	}

	public static void compute(In in, Out out) {
		float[] an = out.angles;
		float a = clamp(in.walkSpeed, 0, 1);
		float walk = smoothstep(0.02f, 0.3f, a);
		float sprint = in.sprinting ? smoothstep(0.5f, 0.9f, a) : 0;
		boolean airborne = in.fallFlying || in.sleeping || in.swimAmount > 0.2f;
		float phi = in.walkPos * 0.6662f;
		// where each leg is in its stride: 0 the heel lands in front, STANCE the toes push off behind
		float gR = frac(phi / (float) (2 * Math.PI) + STANCE), gL = frac(gR + 0.5f);
		boolean grounded = !in.passenger && !airborne;

		// the hips: the standing foot travels back at an even pace, the other swings through quickly, and the
		// whole swing is smaller than the game's scissor stride (the knees and feet make up the rest)
		out.legs = grounded && a > 0.001f;
		float legXR = in.legR[3], legXL = in.legL[3];
		if (out.legs) {
			float amp = 1.4f * a * HIP_SWING;
			out.hipR = hip(gR, amp); out.hipL = hip(gL, amp);
			legXR = out.hipR; legXL = out.hipL;
		}
		out.lean = grounded ? 0.03f * walk + 0.1f * sprint : 0;
		out.leanShift = (float) Math.sin(out.lean) * 12;

		// knees: a small give after the heel lands, a big lift as the leg swings through
		float lift = 1.0f * clamp(a * 1.3f, 0, 1) * (1 + 0.3f * sprint);
		float kneeR = 0.06f + lift * (0.22f * bump(gR, 0.10f, 0.07f) + bump(gR, 0.71f, 0.12f));
		float kneeL = 0.06f + lift * (0.22f * bump(gL, 0.10f, 0.07f) + bump(gL, 0.71f, 0.12f));
		if (in.crouching) { kneeR += 0.6f; kneeL += 0.6f; }

		float ankleR, ankleL;
		if (in.passenger) {
			kneeR = 1.3f; kneeL = 1.3f;                                   // sitting: shins hang down
			ankleR = clamp(0.25f - (legXR + kneeR), -0.8f, 0.9f);
			ankleL = clamp(0.25f - (legXL + kneeL), -0.8f, 0.9f);
		} else if (airborne) {
			kneeR = 0.12f; kneeL = 0.18f;                                 // flying, swimming, lying: legs long, toes pointed
			ankleR = 0.55f; ankleL = 0.55f;
		} else {
			// feet kept level on the ground, heel first at the strike, rolling up on the toes as they push off
			ankleR = clamp(walk * footPitch(gR) - (legXR + kneeR), -0.8f, 0.9f);
			ankleL = clamp(walk * footPitch(gL) - (legXL + kneeL), -0.8f, 0.9f);
			if (!in.onGround) { ankleR = 0.3f * ankleR + 0.25f; ankleL = 0.3f * ankleL + 0.25f; }
		}
		an[Angles.KNEE_R] = kneeR; an[Angles.KNEE_L] = kneeL;
		an[Angles.ANKLE_R] = ankleR; an[Angles.ANKLE_L] = ankleL;

		// elbows: a little bent at rest, more on the forward swing, well bent when running
		float cos = (float) Math.cos(phi);
		an[Angles.ELBOW_R] = elbow(in, true, walk, sprint, Math.max(0, cos), airborne);
		an[Angles.ELBOW_L] = elbow(in, false, walk, sprint, Math.max(0, -cos), airborne);

		// hands: relaxed and slightly curled, closed round anything held
		an[Angles.FINGERS_R] = in.rightHolding ? 1.3f : 0.42f + 0.15f * walk + 0.25f * sprint;
		an[Angles.FINGERS_L] = in.leftHolding ? 1.3f : 0.42f + 0.15f * walk + 0.25f * sprint;
		an[Angles.THUMB_R] = in.rightHolding ? 0.9f : 0.3f;
		an[Angles.THUMB_L] = in.leftHolding ? 0.9f : 0.3f;

		boolean free = !in.passenger && !airborne && !in.rightSwinging && !in.leftSwinging;
		out.twist = free ? -0.085f * walk * cos * (1 - 0.3f * sprint) : 0;
		out.armSwingCut = free ? 0.45f * (1 - 0.4f * sprint) : 0;

		// sink the hips until the lower of the two feet touches the ground
		out.drop = 0;
		if (!in.passenger && !airborne && in.onGround) {
			float[] r = in.legR.clone(), l = in.legL.clone();
			r[3] = legXR; l[3] = legXL;
			r[2] += out.leanShift; l[2] += out.leanShift;
			float low = Math.max(soleLow(r, kneeR, ankleR), soleLow(l, kneeL, ankleL));
			out.drop = clamp(24 - low, 0, MAX_DROP);
		}

		// standing still: slow breathing, the shoulders rising and falling and the arms easing out and back
		float idle = (1 - walk) * (grounded && !in.crouching ? 1 : 0);
		if (idle > 0.01f) {
			float breath = (float) Math.sin(in.age * 0.09f);
			out.drop += 0.12f * idle * (0.5f + 0.5f * breath);
			an[Angles.ELBOW_R] -= 0.04f * idle * (0.5f + 0.5f * breath);
			an[Angles.ELBOW_L] -= 0.04f * idle * (0.5f + 0.5f * (float) Math.sin(in.age * 0.09f + 0.4f));
		}
	}

	private static float elbow(In in, boolean right, float walk, float sprint, float forward, boolean airborne) {
		boolean set = right ? in.rightSet : in.leftSet;
		boolean holding = right ? in.rightHolding : in.leftHolding;
		boolean swinging = right ? in.rightSwinging : in.leftSwinging;
		if (set) return -0.04f;
		if (airborne) return -0.1f;
		if (in.passenger) return -0.6f;
		float e = -(0.14f + walk * (0.10f + 0.40f * forward) + sprint * 0.9f);
		if (in.crouching) e -= 0.3f;
		if (holding) e -= 0.2f;
		if (swinging) e *= 1 - 0.85f * (float) Math.sin(Math.PI * clamp(in.swing, 0, 1));
		return e;
	}

	/** The share of the stride the foot is on the ground; how much of the game's leg swing is kept; the most the hips may sink. */
	static final float STANCE = 0.58f, HIP_SWING = 0.6f, MAX_DROP = 2.2f;

	/** The hip angle through a stride of the given swing: back at an even pace while standing, forward in an easy arc. */
	static float hip(float g, float amp) {
		if (g < STANCE) return -amp * (1 - 2 * g / STANCE);
		return amp * (float) Math.cos(Math.PI * (g - STANCE) / (1 - STANCE));
	}

	/** How far the toes point down (positive) or up through a stride: heel first, flat, then up on the toes. */
	private static float footPitch(float g) {
		return -0.28f * bump(g, 0.0f, 0.07f) + 0.55f * bump(g, 0.6f, 0.07f) - 0.15f * bump(g, 0.8f, 0.1f);
	}

	/** The lowest point of a foot (model y, down is positive) with the leg posed as given. */
	static float soleLow(float[] leg, float knee, float ankle) {
		float low = -Float.MAX_VALUE;
		float[][] pts = {{0, 12, 1.9f}, {0, 12, -2.8f}, {0, 12, -4.4f}};
		for (float[] p0 : pts) {
			float[] p = p0.clone();
			turnX(p, 10.44f, -0.1f, ankle);
			turnX(p, 6, 0, knee);
			// the leg's own turn (z, then y, then x, applied x first) and place
			float x = p[0], y = p[1], z = p[2];
			float cx = (float) Math.cos(leg[3]), sx = (float) Math.sin(leg[3]);
			float y1 = y * cx - z * sx, z1 = y * sx + z * cx;
			float cy = (float) Math.cos(leg[4]), sy = (float) Math.sin(leg[4]);
			float x2 = x * cy + z1 * sy, z2 = -x * sy + z1 * cy;
			float cz = (float) Math.cos(leg[5]), sz = (float) Math.sin(leg[5]);
			float y3 = x2 * sz + y1 * cz;
			low = Math.max(low, leg[1] + y3);
		}
		return low;
	}

	private static void turnX(float[] p, float py, float pz, float a) {
		float c = (float) Math.cos(a), s = (float) Math.sin(a);
		float y = p[1] - py, z = p[2] - pz;
		p[1] = py + y * c - z * s;
		p[2] = pz + y * s + z * c;
	}

	/** A smooth bump of width w round c, on a cycle of 1. */
	static float bump(float g, float c, float w) {
		float d = g - c;
		d -= Math.round(d);
		return (float) Math.exp(-(d / w) * (d / w));
	}

	static float frac(float x) { return x - (float) Math.floor(x); }
	static float clamp(float x, float a, float b) { return Math.max(a, Math.min(b, x)); }
}
