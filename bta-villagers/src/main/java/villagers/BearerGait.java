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
	public static final double REST_SEAT_Y = 54.5, REST_SEAT_Z = -6.871;             // ...and after it, standing still
	private static final double RIDER_HIPS = 12.0 * 0.9375;           // the rider's feet are this far below the seat

	public float legR, legL, waistY;
	public float hipRoll, hipYaw;
	public float torsoPitch, torsoYaw, torsoRoll, torsoY;
	public float headPitch, headYaw, headRoll;
	public float armL, armLRoll, armR, stake;
	public float seatY, seatZ;                                          // where the seat is now, model space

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

		double lean = LEAN + torsoPitch;
		seatY = (float) (PIVOT_Y + SEAT_Y * Math.cos(lean) + SEAT_Z * Math.sin(lean) + waistY + torsoY);
		seatZ = (float) (-SEAT_Y * Math.sin(lean) + SEAT_Z * Math.cos(lean));
		return this;
	}

	/** The rider's feet above the Bearer's, in blocks. */
	public double riderUp() { return (seatY - RIDER_HIPS) / 16.0; }
	/** ...and in front of its centre, in blocks. */
	public double riderForward() { return -seatZ / 16.0; }

	/** The reins hang from the waist; their hand end must follow the rider: this is how far he has moved. */
	public float reinsY() { return (float) (seatY - REST_SEAT_Y - waistY); }
	public float reinsZ() { return (float) (seatZ - REST_SEAT_Z); }
}
