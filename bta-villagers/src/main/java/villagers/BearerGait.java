package villagers;

/**
 * The Bearer's heavy, hunched walk, worked out in one place so that its renderer (the body) and MobBearer
 * (where the rider sits) always agree: when the back heaves forward on a footfall, the saddle and the man
 * in it go with it.
 *
 * Angles are radians, with the same sign as the rotations in bearer.geo.json (they are added on top of them);
 * distances are model pixels.
 *
 * The gait, per stride: each foot lands with the whole body sinking onto it (just enough that the planted foot
 * stays on the ground) and the back slumping a little further on the impact; the hips roll over the leg taking
 * the weight and swing with it, the shoulders twist against them; the head hangs and nods a beat behind the
 * body; the free arm swings late and loose, and the stake arm jolts, the stake held near upright through it.
 * Standing, it breathes: a slow heave of the back.
 */
public final class BearerGait {
	public static final double LEAN = Math.toRadians(24.0);           // the torso's built-in forward lean
	private static final double LEG = 20.0;                            // hip pivot to sole
	private static final double PIVOT_Y = 28.0, SEAT_Y = 55.0 - PIVOT_Y, SEAT_Z = 4.5;   // the seat point, before the lean
	private static final double RS = 0.9375, RIDER_HIPS = (12.0 - 2.7 / 0.9375) * RS;   // his hips sit 2.7px above the seat
	private static final double RIDER_ARM = Math.toRadians(55.0), RIDER_ARM_IN = Math.toRadians(0.0);   // his arms forward, fists drawn in
	private static final double COLLAR_Y = 45.5, COLLAR_Z = -13.2;     // where the reins are made fast, before the lean
	public static final double REST_SEAT_Y, REST_SEAT_Z, HAND_X, HAND_Y, HAND_Z;   // HAND_X: the left fist; the right is -HAND_X
	static {
		double[] seat = torsoPoint(0.0, 55.0, SEAT_Z, 0, 0, 0, 0);
		REST_SEAT_Y = seat[1]; REST_SEAT_Z = seat[2];
		// his fist, as MobRendererBearerRider poses the cultist arm (pivot x 5, y 22): forward, then turned in
		double y1 = -11.0 * Math.cos(RIDER_ARM), z1 = -11.0 * Math.sin(RIDER_ARM);
		HAND_X = (5.0 + Math.cos(RIDER_ARM_IN) + Math.sin(RIDER_ARM_IN) * z1) * RS;
		HAND_Y = REST_SEAT_Y - RIDER_HIPS + (22.0 + y1) * RS;
		HAND_Z = REST_SEAT_Z + (-Math.sin(RIDER_ARM_IN) + Math.cos(RIDER_ARM_IN) * z1) * RS;
	}

	public float legR, legL, waistY;
	public float hipRoll, hipYaw;
	public float torsoPitch, torsoYaw, torsoRoll, torsoY;
	public float headPitch, headYaw, headRoll;
	public float armL, armLRoll, armR, stake;
	public float seatX, seatY, seatZ;                                   // where the seat is now, model space

	public BearerGait set(float limb, float amt, float ticks) {
		double a = Math.max(0.0, Math.min(1.0, amt));
		double p = limb * 0.45;
		double c = Math.cos(p), s = Math.sin(p);
		double thud = 0.5 + 0.5 * Math.cos(2.0 * p - 0.5);         // peaks just after each foot comes down
		double nod = 0.5 + 0.5 * Math.cos(2.0 * p - 1.4);          // ...and the head a beat after that
		double still = 1.0 - a, breathe = Math.sin(ticks * 0.07);

		legR = (float) (c * 0.6 * a);
		legL = -legR;
		waistY = (float) (-LEG * (1.0 - Math.cos(legR)));          // sink so the planted foot stays planted
		torsoY = (float) (-1.4 * a * thud);                         // and the body squashes down onto the hips

		hipRoll = (float) (0.14 * a * s);
		hipYaw = (float) (-0.10 * a * c);

		torsoPitch = (float) (0.09 * a + 0.11 * a * thud + 0.025 * breathe * still);   // hunched lower as it walks
		torsoYaw = (float) (0.13 * a * c);
		torsoRoll = (float) (-0.06 * a * s);

		headPitch = (float) (-0.7 * torsoPitch + 0.11 * a * nod - 0.02 * breathe * still);
		headYaw = (float) (-0.7 * torsoYaw);
		headRoll = (float) (-0.8 * torsoRoll + 0.05 * a * s);

		armL = (float) (0.38 * a * Math.cos(p - 0.4));               // the loose arm swings late, against its leg
		armLRoll = (float) (-0.05 * a * (1.0 + s));
		armR = (float) (0.06 * a * Math.cos(p - 0.3) + 0.06 * a * thud);
		stake = (float) (-0.85 * (torsoPitch + armR));                // the stake stays near upright, wobbling

		double[] seat = torsoPoint(0.0, 55.0, SEAT_Z, torsoPitch, torsoYaw, torsoRoll, torsoY);
		seatX = (float) seat[0];                                    // the saddle is slid back by this to stay under him
		seatY = (float) (seat[1] + waistY);
		seatZ = (float) seat[2];
		return this;
	}

	/** The rider's feet above the Bearer's, in blocks. */
	public double riderUp() { return (seatY - RIDER_HIPS) / 16.0; }
	/** ...and in front of its centre, in blocks. */
	public double riderForward() { return -seatZ / 16.0; }

	/**
	 * A point on the torso (in its own, unleaned coordinates) as it is now, in the waist's space - the same
	 * matrix Dragonfly builds: about the pivot, X (the lean plus pitch) first, then Y, then Z, then the shift.
	 */
	static double[] torsoPoint(double x, double y, double z, double pitch, double yaw, double roll, double shiftY) {
		y -= PIVOT_Y;
		double a = -(LEAN + pitch), ca = Math.cos(a), sa = Math.sin(a);
		double y1 = ca * y - sa * z, z1 = sa * y + ca * z;
		double cb = Math.cos(yaw), sb = Math.sin(yaw);
		double x2 = cb * x + sb * z1, z2 = -sb * x + cb * z1;
		double g = -roll, cg = Math.cos(g), sg = Math.sin(g);
		double x3 = cg * x2 - sg * y1, y3 = sg * x2 + cg * y1;
		return new double[]{x3, y3 + PIVOT_Y + shiftY, z2};
	}

	/**
	 * One rein, run taut from the rider's fist (wherever the saddle has carried him) to the collar (wherever the
	 * heaving back has carried it). side -1 is reinR, +1 reinL. out: rotX, rotY, scaleZ, posX, posY, posZ, to set
	 * on the rein's bone. Its cube lies along -z from its pivot (the fist at rest); the scale stretches it, and the
	 * shift both moves it with the fist and undoes Dragonfly scaling about the origin rather than the pivot.
	 */
	public void rein(int side, double[] out) { rein(side, Math.toDegrees(RIDER_ARM), out); }

	/** ...with his arm on that side held armDeg forward (55 at rest; less as he draws it back, more as he raises it). */
	public void rein(int side, double armDeg, double[] out) {
		double a = Math.toRadians(armDeg);
		double fy = 11.0 * (Math.cos(RIDER_ARM) - Math.cos(a)) * RS, fz = 11.0 * (Math.sin(RIDER_ARM) - Math.sin(a)) * RS;
		double my = seatY - REST_SEAT_Y - waistY, mz = seatZ - REST_SEAT_Z;          // how far the saddle has carried his fist
		reinFrom(side, side * HAND_X, HAND_Y + my + fy, HAND_Z + mz + fz, out);
	}

	/** One rein with no one holding it: hanging from the collar, swinging. */
	public void slackRein(int side, float ticks, double[] out) {
		double[] c = torsoPoint(side * HAND_X, COLLAR_Y, COLLAR_Z, torsoPitch, torsoYaw, torsoRoll, torsoY);
		double sw = Math.sin(ticks * 0.13 + side) * 1.6 + torsoPitch * 6.0;
		reinFrom(side, c[0] + side * 0.6, c[1] - 14.0, c[2] - 2.0 + sw, out);
	}

	/** The rein run from (hx, hy, hz) - its end - to its collar. */
	private void reinFrom(int side, double hx, double hy, double hz, double[] out) {
		double rx = side * HAND_X;
		double[] c0 = torsoPoint(rx, COLLAR_Y, COLLAR_Z, 0, 0, 0, 0);
		double dy0 = c0[1] - HAND_Y, dz0 = c0[2] - HAND_Z;
		double len0 = Math.sqrt(dy0 * dy0 + dz0 * dz0), phi0 = Math.atan2(dy0, -dz0);
		double[] c = torsoPoint(rx, COLLAR_Y, COLLAR_Z, torsoPitch, torsoYaw, torsoRoll, torsoY);
		double dx = c[0] - hx, dy = c[1] - hy, dz = c[2] - hz;
		double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
		dx /= len; dy /= len; dz /= len;
		double k = len / len0;
		out[0] = phi0 - Math.atan2(dy, Math.sqrt(dx * dx + dz * dz));
		out[1] = Math.atan2(-dx, -dz);
		out[2] = k;
		out[3] = hx - rx + (k - 1.0) * HAND_Z * dx;
		out[4] = hy - HAND_Y + (k - 1.0) * HAND_Z * dy;
		out[5] = hz - HAND_Z + (k - 1.0) * HAND_Z * dz;
	}
}
