package humanavatars.mesh;

/**
 * How the body is cut and shaped: grid spacing per level of detail, how round the shapes are, how much of their
 * sculpted profile they keep (0 = straight-sided boxes), and whether they get baked shading in the creases.
 */
public enum Look {
	/** The game's own blocky body and skin, unchanged, but bending at the elbows and knees with the natural walk. */
	CLASSIC(new float[] {1.0f, 2.0f, 4.0f}, 0.04f, 0.04f, 0f, false, false),
	/** The smooth human body. */
	SMOOTH(new float[] {1.0f, 1.9f, 3.4f}, 1f, 1f, 1f, true, false),
	/** The game's own block proportions, every edge crisply bevelled, like a sculpted figure. */
	PREMIUM(new float[] {0.9f, 1.6f, 3.0f}, 0.32f, 0.32f, 0f, true, false),
	/** Human anatomy: a smaller head, broad shoulders, chest, waist, muscles and joints. */
	REALISTIC(new float[] {0.75f, 1.5f, 3.0f}, 1.35f, 0.85f, 1f, true, true),
	/** A few big facets per face, shaded flat. */
	LOW_POLY(new float[] {2.9f, 3.6f, 4.6f}, 2.6f, 1.6f, 1f, true, false);

	public final float[] steps;
	public final float round, roundY, profile;
	public final boolean shaded, anatomy;

	/** Plain boxes: no neck, hands, fingers or feet. */
	public boolean classic() { return this == CLASSIC; }

	Look(float[] steps, float round, float roundY, float profile, boolean shaded, boolean anatomy) {
		this.steps = steps; this.round = round; this.roundY = roundY; this.profile = profile; this.shaded = shaded; this.anatomy = anatomy;
	}
}
