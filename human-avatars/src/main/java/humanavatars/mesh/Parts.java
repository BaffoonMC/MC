package humanavatars.mesh;

import static humanavatars.mesh.CubeData.*;
import static humanavatars.mesh.MeshBuilder.ALL;
import static humanavatars.mesh.Shape.smoothstep;

/**
 * The smooth human body, part by part, built from a model's own boxes: sizes, joints and texture all come from the
 * box it replaces, so it fits wide and slim skins, a skin's outer layer and armour alike.
 */
public final class Parts {
	private Parts() {}

	public enum Role {
		/** The skin's head, with a neck. */ HEAD,
		/** A shell over the head: the hat layer or a helmet. */ HEAD_SHELL,
		/** The torso, or a shell over it (jacket, chestplate, the top of leggings). */ BODY,
		/** The skin's arm: upper arm, forearm, a hand with four fingers and a thumb. */ ARM,
		/** The sleeve layer: arm and hand, no fingers. */ ARM_SLEEVE,
		/** A chestplate's arm: down to the wrist, leaving the hand bare. */ ARM_ARMOR,
		/** The skin's leg, with a foot. */ LEG,
		/** The trouser layer, or boots: leg and foot. */ LEG_SHELL,
		/** Leggings: the leg down to the ankle, no foot. */ LEG_LEGGINGS
	}

	/** Where the elbow sits in the game's arm box (pixels from the shoulder pivot): the held item turns about it too. */
	public static final float ELBOW_Y = -2 + 0.52f * 12;

	/** Grid spacing in pixels for each level of detail. */
	public static final float[] STEP = {1.0f, 1.9f, 3.4f};
	public static RestMesh build(Role role, boolean right, CubeData c, int lod) { return build(role, right, c, lod, Look.SMOOTH); }

	/** The look of the mesh being built (shapes read it while it is built). */
	static Look LOOK = Look.SMOOTH;

	public static RestMesh build(Role role, boolean right, CubeData c, int lod, Look look) {
		if (c.empty()) return RestMesh.EMPTY;
		MeshBuilder mb = new MeshBuilder(look.steps[Math.max(0, Math.min(look.steps.length - 1, lod))], look == Look.LOW_POLY);
		LOOK = look;
		Shape.ROUND_SCALE[0] = look.round;
		Shape.ROUND_SCALE_Y[0] = look.roundY;
		Shape.PROFILE_MIX[0] = look.profile;
		try {
			switch (role) {
				case HEAD, HEAD_SHELL -> head(mb, c, role == Role.HEAD);
				case BODY -> body(mb, c);
				case ARM, ARM_SLEEVE, ARM_ARMOR -> arm(mb, c, role, right, lod);
				case LEG, LEG_SHELL, LEG_LEGGINGS -> leg(mb, c, role, right);
			}
		} finally {
			LOOK = Look.SMOOTH;
			Shape.ROUND_SCALE[0] = 1f;
			Shape.ROUND_SCALE_Y[0] = 1f;
			Shape.PROFILE_MIX[0] = 1f;
		}
		return mb.build(role == Role.HEAD ? Bones.BODY : -1);
	}

	/** Bones a mesh may blend towards (the neck leans on the body). */
	public static final class Bones { public static final int HEAD = 0, BODY = 1; }

	// ---------------------------------------------------------------- the shapes, shared by the body, its shells and its 3D pixels

	// realistic anatomy: rows of t (0 top, 1 bottom), width, front depth, back depth
	static final float[] REAL_HEAD = {
		0.00f, 0.94f, 0.94f, 0.96f,
		0.40f, 1.00f, 1.00f, 1.03f,
		0.72f, 0.96f, 1.00f, 0.98f,
		1.00f, 0.80f, 0.92f, 0.84f};
	static final float[] REAL_BODY = {
		0.00f, 0.97f, 0.96f, 0.98f,
		0.12f, 1.07f, 1.04f, 1.05f,
		0.30f, 1.02f, 1.15f, 1.06f,
		0.52f, 0.90f, 1.03f, 0.98f,
		0.68f, 0.82f, 0.94f, 0.93f,
		0.88f, 0.93f, 0.98f, 1.07f,
		1.00f, 0.91f, 0.96f, 1.05f};
	static final float[] REAL_ARM = {
		0.00f, 0.90f, 0.95f, 0.95f,
		0.10f, 0.96f, 1.00f, 1.00f,
		0.28f, 0.80f, 0.93f, 0.86f,
		0.46f, 0.73f, 0.82f, 0.80f,
		0.54f, 0.68f, 0.76f, 0.76f,
		0.66f, 0.77f, 0.83f, 0.81f,
		0.88f, 0.62f, 0.68f, 0.68f,
		1.00f, 0.56f, 0.62f, 0.62f};
	static final float[] REAL_LEG = {
		0.00f, 1.00f, 1.00f, 1.06f,
		0.12f, 1.00f, 1.02f, 1.11f,
		0.32f, 0.90f, 0.98f, 0.94f,
		0.48f, 0.79f, 0.90f, 0.84f,
		0.56f, 0.80f, 0.88f, 0.90f,
		0.68f, 0.82f, 0.84f, 1.05f,
		0.84f, 0.68f, 0.74f, 0.80f,
		1.00f, 0.58f, 0.66f, 0.66f};

	static Shape headShape(Box geo, float s, float g) {
		float r = 2.0f * s + g * 0.6f;
		if (LOOK.anatomy) {
			float u = 1f / Math.max(0.01f, Shape.ROUND_SCALE[0]), uy = 1f / Math.max(0.01f, Shape.ROUND_SCALE_Y[0]);
			return new Shape.RoundBox(geo, r * 0.9f * u, (r + 0.35f * s) * uy, (1.45f * s + g * 0.5f) * uy, r * 0.9f * u, REAL_HEAD);
		}
		return new Shape.RoundBox(geo, r, r + 0.35f * s, 1.45f * s + g * 0.5f, r,
			0.00f, 0.97f, 0.97f, 0.97f,
			0.45f, 1.00f, 1.00f, 1.02f,
			0.80f, 0.98f, 1.00f, 0.98f,
			1.00f, 0.91f, 0.97f, 0.92f);
	}

	static Shape bodyShape(Box geo, float g) {
		if (LOOK.anatomy) return new Shape.RoundBox(geo, 1.3f + g, 1.1f + g * 0.5f, 0.9f + g * 0.5f, 1.45f + g, REAL_BODY);
		return new Shape.RoundBox(geo, 1.3f + g, 1.1f + g * 0.5f, 0.9f + g * 0.5f, 1.45f + g,
			0.00f, 1.00f, 1.00f, 1.00f,
			0.22f, 1.00f, 1.09f, 1.02f,
			0.45f, 0.96f, 1.05f, 1.00f,
			0.68f, 0.89f, 0.98f, 0.98f,
			0.88f, 0.95f, 1.00f, 1.05f,
			1.00f, 0.96f, 0.98f, 1.02f);
	}

	static Shape armShape(Box geo, float W, float D, float k, float g) {
		if (LOOK.anatomy) return new Shape.RoundBox(geo, W / 2 * 0.84f + g, 1.9f * k + g * 0.5f, 0.9f * k, D / 2 * 0.84f + g, REAL_ARM);
		return new Shape.RoundBox(geo, W / 2 * 0.84f + g, 1.9f * k + g * 0.5f, 0.9f * k, D / 2 * 0.84f + g,
			0.00f, 0.98f, 0.98f, 0.98f,
			0.14f, 0.99f, 1.00f, 1.00f,
			0.36f, 0.88f, 0.95f, 0.90f,
			0.56f, 0.76f, 0.80f, 0.80f,
			0.70f, 0.82f, 0.86f, 0.85f,
			1.00f, 0.66f, 0.72f, 0.72f);
	}

	static Shape palmShape(Box geo, float pt, float k, float g) {
		return new Shape.RoundBox(geo, pt / 2 * 0.8f + g, 0.75f * k, 0.7f * k, 0.95f * k + g,
			0.00f, 0.84f, 0.86f, 0.86f,
			0.45f, 1.00f, 1.00f, 1.00f,
			1.00f, 0.96f, 1.00f, 1.00f);
	}

	static Shape legShape(Box geo, float W, float D, float k, float g) {
		if (LOOK.anatomy) return new Shape.RoundBox(geo, W / 2 * 0.88f + g, 1.6f * k + g * 0.5f, 0.7f * k, D / 2 * 0.88f + g, REAL_LEG);
		return new Shape.RoundBox(geo, W / 2 * 0.88f + g, 1.6f * k + g * 0.5f, 0.7f * k, D / 2 * 0.88f + g,
			0.00f, 1.00f, 1.00f, 1.00f,
			0.20f, 1.01f, 1.02f, 1.02f,
			0.46f, 0.90f, 0.95f, 0.90f,
			0.57f, 0.86f, 0.96f, 0.84f,
			0.72f, 0.88f, 0.90f, 1.00f,
			1.00f, 0.70f, 0.76f, 0.74f);
	}

	// ---------------------------------------------------------------- head

	private static void head(MeshBuilder mb, CubeData c, boolean neck) {
		Box base = Box.of(c);
		float g = c.grow, s = base.w() / 8f;
		Box geo = base.grow(g);
		float cx = base.cx(), cz = base.cz(), hy1 = base.y1;
		if (LOOK.shaded) mb.shade = (x, y, z, nx, ny, nz) -> hemi(ny) * (y > hy1 - 0.2f * s ? 0.74f : 1f);
		// realistic: a smaller head (about 1/7 of the body instead of 1/4), shrunk towards the neck
		float hs = LOOK.anatomy ? 0.84f : 1f;
		float[] headRot = hs < 1 ? new float[] {hs, 0, 0, 0, hs, 0, 0, 0, hs} : null;
		float[] headPivot = {cx, hy1, cz};
		mb.box(geo, headShape(geo, s, g), c, MeshBuilder.texBox(geo, base), MeshBuilder.NONE, ALL, headRot, headPivot, 0);
		if (!neck || base.h() < 6 || LOOK.classic()) return;
		float nw = base.w() * 0.22f, nd = base.d() * 0.21f;
		Box ng = new Box(cx - nw, base.y1 - 1.7f * s, cz - nd - 0.2f * s, cx + nw, base.y1 + 1.5f * s, cz + nd - 0.2f * s);
		Shape ns = new Shape.RoundBox(ng, nw * 0.98f, 0.3f, 0.3f, nd * 0.98f,
			0f, 0.94f, 0.94f, 0.94f,
			1f, 1.06f, 1.06f, 1.06f);
		float y1 = base.y1;
		MeshBuilder.Sampler under = (face, x, y, z, out) -> {           // the neck takes the colours under the chin
			out[0] = cx + (x - cx) * 1.5f; out[1] = y1; out[2] = cz + (z - cz) * 1.5f;
			return PY;
		};
		MeshBuilder.Weights toBody = (x, y, z, w) -> w.alt = smoothstep(y1 - 0.7f * s, y1 + 1.0f * s, y);
		mb.box(ng, ns, c, under, toBody, bit(NX) | bit(PX) | bit(NZ) | bit(PZ), null, null, 0);
	}

	// ---------------------------------------------------------------- torso

	private static void body(MeshBuilder mb, CubeData c) {
		Box base = Box.of(c);
		float g = c.grow;
		Box geo = base.grow(g);
		if (LOOK.shaded) {
			float cx = base.cx(), hw = base.w() / 2, y0 = base.y0, h = base.h();
			mb.shade = (x, y, z, nx, ny, nz) -> {
				float side = Math.abs(x - cx) / hw, v = (y - y0) / h;
				float pit = smoothstep(0.62f, 1.0f, side) * (1 - smoothstep(0.18f, 0.55f, v)) * Math.max(0, Math.abs(nx));
				float crotch = smoothstep(0.86f, 1.0f, v) * (1 - smoothstep(0.0f, 0.45f, side));
				float collar = (1 - smoothstep(0.0f, 0.08f, v)) * (1 - smoothstep(0.2f, 0.5f, side));
				return hemi(ny) * (1 - 0.3f * pit) * (1 - 0.22f * crotch) * (1 - 0.16f * collar);
			};
		}
		mb.box(geo, bodyShape(geo, g), c, MeshBuilder.texBox(geo, base), MeshBuilder.NONE, ALL, null, null, 0);
	}

	// ---------------------------------------------------------------- arm and hand

	private static void arm(MeshBuilder mb, CubeData c, Role role, boolean right, int lod) {
		Box base = Box.of(c);
		float g = c.grow;
		float W = base.w(), D = base.d(), L = base.h(), top = base.y0, cx = base.cx(), cz = base.cz();
		float k = L / 12f;
		float sIn = right ? 1 : -1;                                   // the palm faces the body
		float wristY = top + 0.85f * L, elbowY = top + 0.52f * L;
		int jE = mb.joint(new Joint(cx, elbowY, cz, 1, 0, 0, right ? Angles.ELBOW_R : Angles.ELBOW_L, 1));
		if (LOOK.shaded) {
			mb.shade = (x, y, z, nx, ny, nz) -> {
				float inner = Math.max(0, nx * sIn);
				float pit = inner * (1 - smoothstep(top + 0.5f * k, top + 3.5f * k, y));
				return hemi(ny) * (1 - 0.1f * inner) * (1 - 0.3f * pit);
			};
		}

		if (LOOK.classic()) {
			// the game's own arm box, hand and all, bending at the elbow
			Box whole = base.grow(g);
			MeshBuilder.Weights bend = (x, y, z, w) -> w.add(jE, smoothstep(elbowY - 1.0f * k, elbowY + 1.0f * k, y));
			mb.box(whole, armShape(whole, W, D, k, g), c, MeshBuilder.texBox(whole, base), bend, ALL, null, null, 0);
			return;
		}

		float limbEnd = role == Role.ARM_ARMOR ? wristY + 0.25f * k : wristY + 0.1f * k;
		Box limbGeo = base.y(top, limbEnd).grow(g);
		Shape limb = armShape(limbGeo, W, D, k, g);
		MeshBuilder.Weights elbow = (x, y, z, w) -> w.add(jE, smoothstep(elbowY - 1.3f * k, elbowY + 1.3f * k, y));
		mb.box(limbGeo, limb, c, MeshBuilder.texBox(limbGeo, base.y(top, limbEnd)), elbow, ALL, null, null, 0);
		if (role == Role.ARM_ARMOR) return;

		MeshBuilder.Weights forearm = (x, y, z, w) -> w.add(jE, 1);
		float pt = W * 0.48f, pw = D * 0.72f;
		float palmTop = top + 0.82f * L, palmBot = top + L - 0.05f * k;
		Box palmGeo = new Box(cx - pt / 2, palmTop, cz - pw / 2, cx + pt / 2, palmBot, cz + pw / 2).grow(g);
		Shape palm = palmShape(palmGeo, pt, k, g);
		mb.box(palmGeo, palm, c, MeshBuilder.texBox(palmGeo, base.y(wristY, base.y1)), forearm, ALL, null, null, 0);
		if (role != Role.ARM || lod >= 2) return;

		// four fingers in a row from front (index) to back (little finger), hanging from the palm
		int curl = right ? Angles.FINGERS_R : Angles.FINGERS_L;
		float[] lengths = {1.75f, 1.95f, 1.85f, 1.45f};
		float fw = pw / 4 * 0.86f, ft = pt * 0.36f;
		float fx = cx + sIn * pt * 0.10f;
		float fTop = palmBot - 0.35f * k;
		for (int i = 0; i < 4; i++) {
			float fz = cz + (-0.375f + 0.25f * i) * pw;
			float len = lengths[i] * k, mid = fTop + 0.5f * len;
			Box fg = new Box(fx - ft / 2, fTop, fz - fw / 2, fx + ft / 2, fTop + len, fz + fw / 2);
			Shape fs = new Shape.RoundBox(fg, ft / 2 * 0.97f, 0.2f, fw / 2 * 0.95f, fw / 2 * 0.97f,
				0f, 1.00f, 1.00f, 1.00f,
				1f, 0.84f, 0.84f, 0.84f);
			float bend = 1 + 0.06f * i;
			int mcp = mb.joint(new Joint(fx, fTop + 0.15f * k, fz, 0, 0, 1, curl, -sIn * bend));
			int pip = mb.joint(new Joint(fx, mid, fz, 0, 0, 1, curl, -sIn * 1.15f * bend));
			MeshBuilder.Weights fingerW = (x, y, z, w) -> w.add(jE, 1)
				.add(mcp, smoothstep(fTop - 0.1f * k, fTop + 0.45f * k, y))
				.add(pip, smoothstep(mid - 0.25f * k, mid + 0.25f * k, y));
			Box tex = new Box(fx - ft / 2, base.y1 - 0.9f * k, fz - fw / 2, fx + ft / 2, base.y1, fz + fw / 2);
			mb.box(fg, fs, c, MeshBuilder.texBox(fg, tex), fingerW, ALL & ~bit(NY), null, null, lod == 0 ? 2 : 1);
		}

		// the thumb, from the front of the palm on its inner side, pointing down and forward
		int thumbA = right ? Angles.THUMB_R : Angles.THUMB_L;
		float tl = 1.55f * k, tw = 0.8f * k, tt = 0.82f * k;
		float bx = cx + sIn * pt * 0.2f, by = palmTop + 0.5f * k, bz = cz - pw / 2 + 0.3f * k;
		Box tg = new Box(bx - tt / 2, by, bz - tw / 2, bx + tt / 2, by + tl, bz + tw / 2);
		Shape ts = new Shape.RoundBox(tg, tt / 2 * 0.97f, 0.25f, tw / 2 * 0.95f, tw / 2 * 0.97f,
			0f, 1.00f, 1.00f, 1.00f,
			1f, 0.86f, 0.86f, 0.86f);
		float[] rot = mul(rotZ(-sIn * 0.32f), rotX(-0.6f));
		float[] pivot = {bx, by, bz};
		int tj = mb.joint(new Joint(bx, by + 0.2f * k, bz, 0, 0.3f, 1, thumbA, -sIn * 0.8f));
		float frontZ = base.z0, bottom = base.y1;
		MeshBuilder.Sampler thumbTex = (face, x, y, z, out) -> {
			float along = Math.max(0, Math.min(1, (y - by) / tl));
			out[0] = x; out[1] = bottom - 2.2f * k + along * 2.2f * k; out[2] = frontZ;
			if (face == PY) { out[1] = bottom; out[2] = frontZ + 0.5f; return PY; }
			return NZ;
		};
		MeshBuilder.Weights thumbW = (x, y, z, w) -> w.add(jE, 1).add(tj, smoothstep(by - 0.1f * k, by + 0.6f * k, y));
		mb.box(tg, ts, c, thumbTex, thumbW, ALL & ~bit(NY), rot, pivot, lod == 0 ? 2 : 1);
	}

	// ---------------------------------------------------------------- leg and foot

	private static void leg(MeshBuilder mb, CubeData c, Role role, boolean right) {
		Box base = Box.of(c);
		float g = c.grow;
		float W = base.w(), D = base.d(), L = base.h(), top = base.y0, cx = base.cx(), cz = base.cz();
		float k = L / 12f;
		float kneeY = top + 0.5f * L, ankleY = top + 0.87f * L;
		int jK = mb.joint(new Joint(cx, kneeY, cz, 1, 0, 0, right ? Angles.KNEE_R : Angles.KNEE_L, 1));
		int jA = mb.joint(new Joint(cx, ankleY, cz - 0.1f * k, 1, 0, 0, right ? Angles.ANKLE_R : Angles.ANKLE_L, 1));
		if (LOOK.shaded) {
			float sIn = right ? 1 : -1;
			mb.shade = (x, y, z, nx, ny, nz) -> {
				float inner = Math.max(0, nx * sIn);
				float hip = 1 - smoothstep(top, top + 2.2f * k, y);
				float knee = Math.max(0, nz) * (1 - smoothstep(0.4f * k, 1.4f * k, Math.abs(y - kneeY)));
				return hemi(ny) * (1 - 0.15f * inner) * (1 - 0.26f * hip) * (1 - 0.16f * knee);
			};
		}

		if (LOOK.classic()) {
			// the game's own leg box, bending at the knee (no separate foot)
			Box whole = base.grow(g);
			MeshBuilder.Weights bend = (x, y, z, w) -> w.add(jK, smoothstep(kneeY - 1.0f * k, kneeY + 1.0f * k, y));
			mb.box(whole, legShape(whole, W, D, k, g), c, MeshBuilder.texBox(whole, base), bend, ALL, null, null, 0);
			return;
		}

		float limbEnd = role == Role.LEG_LEGGINGS ? top + 0.93f * L : ankleY + 0.15f * k;
		Box limbGeo = base.y(top, limbEnd).grow(g);
		Shape limb = legShape(limbGeo, W, D, k, g);
		MeshBuilder.Weights legW = (x, y, z, w) -> w.add(jK, smoothstep(kneeY - 1.4f * k, kneeY + 1.4f * k, y))
			.add(jA, smoothstep(ankleY - 0.5f * k, ankleY + 0.3f * k, y));
		mb.box(limbGeo, limb, c, MeshBuilder.texBox(limbGeo, base.y(top, limbEnd)), legW, ALL, null, null, 0);
		if (role == Role.LEG_LEGGINGS) return;
		foot(mb, c, role == Role.LEG ? g : g * 0.6f, jK, jA, ankleY);
	}

	private static void foot(MeshBuilder mb, CubeData c, float fg, int jK, int jA, float ankleY) {
		Box base = Box.of(c);
		float W = base.w(), D = base.d(), L = base.h(), top = base.y0, cx = base.cx(), cz = base.cz();
		float k = L / 12f;
		float fwid = W * 0.93f, zToe = cz - D / 2 - 2.4f * (D / 4), zHeel = cz + D / 2 - 0.1f * k;
		float fTop = top + 0.83f * L, fBot = base.y1;
		Box footGeo = new Box(cx - fwid / 2, fTop, zToe, cx + fwid / 2, fBot, zHeel).grow(fg);
		Shape foot = new Shape.Foot(footGeo, 1.0f * k + fg, 0.9f * k, 0.5f * k, 1.25f * k + fg, cz - 0.5f * k, 0.5f);
		float bz0 = base.z0, bz1 = base.z1, by1 = base.y1;
		float gz0 = footGeo.z0, gz1 = footGeo.z1, gy0 = footGeo.y0, gy1 = footGeo.y1;
		MeshBuilder.Sampler shoe = (face, x, y, z, out) -> {
			float zt = bz0 + (z - gz0) / (gz1 - gz0) * (bz1 - bz0);                    // the foot's length onto the leg's depth
			float yt = ankleY + (y - gy0) / (gy1 - gy0) * (by1 - ankleY);              // its height onto the lowest rows
			out[0] = x; out[1] = yt; out[2] = zt;
			if (face == NY) {                                                           // the top of the foot shows the front of the shoe
				float along = Math.max(0, Math.min(1, (cz - z) / Math.max(1e-4f, cz - gz0)));
				out[1] = ankleY + along * (by1 - 0.8f * k - ankleY);           // ankle to toe cap, above the sole line
				out[2] = bz0;
				return NZ;
			}
			return face;
		};
		MeshBuilder.Weights footW = (x, y, z, w) -> w.add(jK, 1).add(jA, 1);
		mb.box(footGeo, foot, c, shoe, footW, ALL, null, null, 0);
	}

	// ---------------------------------------------------------------- the 3D overlay

	/** How far the 3D pixels stand out: on the head (hair, hats), and elsewhere. */
	public static final float LIFT_HEAD = 0.85f, LIFT_BODY = 0.5f, SINK = 0.12f;

	/**
	 * The skin's outer layer as small 3D blocks, one per solid pixel, standing on the smooth body and bending with
	 * it. The feet keep a thin shell (their colours come from several faces at once). Only for the outer-layer roles.
	 */
	public static RestMesh buildVoxels(Role role, boolean right, CubeData c, Pixels px) {
		if (c.empty()) return RestMesh.EMPTY;
		MeshBuilder mb = new MeshBuilder(STEP[0]);
		Box base = Box.of(c);
		float W = base.w(), D = base.d(), L = base.h(), top = base.y0, cx = base.cx(), cz = base.cz();
		float k = L / 12f;
		switch (role) {
			case HEAD_SHELL -> mb.voxels(base, headShape(base, base.w() / 8f, 0), c, base, MeshBuilder.NONE, ALL, px, LIFT_HEAD, SINK);
			case BODY -> mb.voxels(base, bodyShape(base, 0), c, base, MeshBuilder.NONE, ALL, px, LIFT_BODY, SINK);
			case ARM_SLEEVE -> {
				float wristY = top + 0.85f * L, elbowY = top + 0.52f * L;
				int jE = mb.joint(new Joint(cx, elbowY, cz, 1, 0, 0, right ? Angles.ELBOW_R : Angles.ELBOW_L, 1));
				MeshBuilder.Weights elbow = (x, y, z, w) -> w.add(jE, smoothstep(elbowY - 1.3f * k, elbowY + 1.3f * k, y));
				float limbEnd = wristY + 0.1f * k;
				Box limbGeo = base.y(top, limbEnd);
				mb.voxels(limbGeo, armShape(limbGeo, W, D, k, 0), c, base.y(top, limbEnd), elbow, ALL & ~bit(PY), px, LIFT_BODY, SINK);
				float pt = W * 0.48f, pw = D * 0.72f;
				float palmTop = top + 0.82f * L, palmBot = top + L - 0.05f * k;
				Box palmGeo = new Box(cx - pt / 2, palmTop, cz - pw / 2, cx + pt / 2, palmBot, cz + pw / 2);
				MeshBuilder.Weights forearm = (x, y, z, w) -> w.add(jE, 1);
				mb.voxels(palmGeo, palmShape(palmGeo, pt, k, 0), c, base.y(wristY, base.y1), forearm, ALL & ~bit(NY), px, LIFT_BODY * 0.7f, SINK);
			}
			case LEG_SHELL -> {
				float kneeY = top + 0.5f * L, ankleY = top + 0.87f * L;
				int jK = mb.joint(new Joint(cx, kneeY, cz, 1, 0, 0, right ? Angles.KNEE_R : Angles.KNEE_L, 1));
				int jA = mb.joint(new Joint(cx, ankleY, cz - 0.1f * k, 1, 0, 0, right ? Angles.ANKLE_R : Angles.ANKLE_L, 1));
				MeshBuilder.Weights legW = (x, y, z, w) -> w.add(jK, smoothstep(kneeY - 1.4f * k, kneeY + 1.4f * k, y))
					.add(jA, smoothstep(ankleY - 0.5f * k, ankleY + 0.3f * k, y));
				float limbEnd = ankleY + 0.15f * k;
				Box limbGeo = base.y(top, limbEnd);
				mb.voxels(limbGeo, legShape(limbGeo, W, D, k, 0), c, base.y(top, limbEnd), legW, ALL & ~bit(PY), px, LIFT_BODY, SINK);
				foot(mb, c, c.grow * 0.6f, jK, jA, ankleY);
			}
			default -> { return build(role, right, c, 0); }
		}
		return mb.build(-1);
	}

	// ---------------------------------------------------------------- small helpers

	static int bit(int face) { return 1 << face; }

	/** Sky light from above: surfaces facing down (y grows downwards here) are darker. */
	static float hemi(float ny) { return 1 - 0.27f * Math.max(0, ny) + 0.03f * Math.max(0, -ny); }

	static float[] rotX(float a) {
		float c = (float) Math.cos(a), s = (float) Math.sin(a);
		return new float[] {1, 0, 0, 0, c, -s, 0, s, c};
	}

	static float[] rotZ(float a) {
		float c = (float) Math.cos(a), s = (float) Math.sin(a);
		return new float[] {c, -s, 0, s, c, 0, 0, 0, 1};
	}

	static float[] mul(float[] a, float[] b) {
		float[] r = new float[9];
		for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) {
			float s = 0;
			for (int k = 0; k < 3; k++) s += a[i * 3 + k] * b[k * 3 + j];
			r[i * 3 + j] = s;
		}
		return r;
	}
}
