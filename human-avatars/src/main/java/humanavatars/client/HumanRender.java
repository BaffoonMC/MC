package humanavatars.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import humanavatars.HumanAvatars;
import humanavatars.mesh.Angles;
import humanavatars.mesh.CubeData;
import humanavatars.mesh.Gait;
import humanavatars.mesh.Parts;
import humanavatars.mesh.Parts.Role;
import humanavatars.mesh.RestMesh;
import humanavatars.mesh.Skinner;
import humanavatars.mixin.ModelPartAccess;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.UvMapping;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Draws a player as the smooth human body: the game's player model is posed as usual (with this mod's walk added),
 * then each of its boxes is swapped for its smooth part, bent at the joints and drawn with the skin. Armour is drawn
 * the same way, over the same skeleton, so it bends with the body.
 */
public final class HumanRender {
	private HumanRender() {}

	// ------------------------------------------------------------------ meshes, made once per box

	private static final Map<ModelPart.Cube, CubeData> CUBES = new WeakHashMap<>();
	private static final Map<ModelPart.Cube, Map<Integer, RestMesh>> MESHES = new WeakHashMap<>();

	static CubeData cube(ModelPart.Cube c) {
		CubeData d = CUBES.get(c);
		if (d == null) {
			ModelPart.Polygon[] ps = c.polygons;
			float[][] polys = new float[ps.length][];
			int n = 0;
			for (ModelPart.Polygon p : ps) {
				if (p == null) continue;
				ModelPart.Vertex[] vs = p.vertices();
				if (vs.length < 4) continue;
				float[] f = new float[20];
				for (int k = 0; k < 4; k++) {
					f[k * 5] = vs[k].x(); f[k * 5 + 1] = vs[k].y(); f[k * 5 + 2] = vs[k].z();
					f[k * 5 + 3] = vs[k].u(); f[k * 5 + 4] = vs[k].v();
				}
				polys[n++] = f;
			}
			d = new CubeData(c.minX, c.minY, c.minZ, c.maxX, c.maxY, c.maxZ, java.util.Arrays.copyOf(polys, n));
			CUBES.put(c, d);
		}
		return d;
	}

	static RestMesh mesh(ModelPart.Cube c, Role role, boolean right, int lod) {
		Map<Integer, RestMesh> m = MESHES.computeIfAbsent(c, k -> new HashMap<>());
		humanavatars.mesh.Look look = HumanAvatars.look();
		int key = role.ordinal() * 8 + (right ? 4 : 0) + lod + look.ordinal() * 1000;
		RestMesh r = m.get(key);
		if (r == null) {
			Role use = role == Role.ARM && !HumanAvatars.fingers ? Role.ARM_SLEEVE : role;
			try {
				r = Parts.build(use, right, cube(c), lod, look);
			} catch (RuntimeException e) {
				HumanAvatars.LOG.warn("Human Avatars: could not shape a {} box: {}", role, e.toString());
				r = RestMesh.EMPTY;
			}
			m.put(key, r);
		}
		return r;
	}

	/** The 3D outer layer for a box, per skin (dropped when the skin's pixels are). */
	private static final Map<humanavatars.mesh.Pixels, Map<ModelPart.Cube, Map<Integer, RestMesh>>> VOXELS = new WeakHashMap<>();

	static RestMesh voxelMesh(ModelPart.Cube c, Role role, boolean right, humanavatars.mesh.Pixels px) {
		Map<Integer, RestMesh> m = VOXELS.computeIfAbsent(px, k -> new java.util.IdentityHashMap<>()).computeIfAbsent(c, k -> new HashMap<>());
		int key = role.ordinal() * 2 + (right ? 1 : 0);
		RestMesh r = m.get(key);
		if (r == null) {
			try {
				r = Parts.buildVoxels(role, right, cube(c), px);
			} catch (RuntimeException e) {
				HumanAvatars.LOG.warn("Human Avatars: could not build the 3D layer of a {} box: {}", role, e.toString());
				r = Parts.build(role, right, cube(c), 1);
			}
			m.put(key, r);
		}
		return r;
	}

	/** An outer-layer box: as 3D pixels when they are known (close up), else as a thin shell. */
	static void shell(Batch b, ModelPart part, float[] bone, Role role, boolean right, int lod, float[] angles, humanavatars.mesh.Pixels px) {
		if (px == null || lod > 0) { add(b, part, bone, null, role, right, Math.max(lod, 1), angles); return; }
		for (ModelPart.Cube c : cubes(part)) {
			RestMesh m = voxelMesh(c, role, right, px);
			if (m.vertexCount == 0) continue;
			b.room(m.vertexCount * Skinner.STRIDE);
			b.end = SKINNER.pose(m, bone, null, angles, b.buf, b.end);
		}
	}

	static humanavatars.mesh.Pixels pixels(net.minecraft.resources.Identifier skin, int lod) {
		return HumanAvatars.layer3d && lod == 0 && HumanAvatars.style == HumanAvatars.Style.NORMAL ? SkinPixels.get(skin) : null;
	}

	static List<ModelPart.Cube> cubes(ModelPart p) {
		return ((ModelPartAccess) (Object) p).humanavatars$cubes();
	}

	// ------------------------------------------------------------------ the skeleton of the player being drawn

	/** Bone matrices (3x4, pixels in and out) and joint angles for one player this frame. */
	static final class Skeleton {
		Object state;
		int id, lod;
		float[] root, head, body, rArm, lArm, rLeg, lLeg;
		final float[] angles = new float[Angles.COUNT];
	}

	/** The player whose layers are being drawn right now, so its armour can follow the same bones. */
	static Skeleton current;
	private static int armorCalls;
	private static final Skeleton SKELETON = new Skeleton();
	private static final Skeleton HAND = new Skeleton();

	public static void endPlayer() { current = null; }

	static final float[] IDENTITY = {1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0};

	/** The part's own place and turn (as the game applies it), after parent: all in pixels. */
	static float[] place(float[] parent, ModelPart p) {
		float cx = (float) Math.cos(p.xRot), sx = (float) Math.sin(p.xRot);
		float cy = (float) Math.cos(p.yRot), sy = (float) Math.sin(p.yRot);
		float cz = (float) Math.cos(p.zRot), sz = (float) Math.sin(p.zRot);
		// R = Rz * Ry * Rx, then the part's scale
		float r00 = cz * cy, r01 = cz * sy * sx - sz * cx, r02 = cz * sy * cx + sz * sx;
		float r10 = sz * cy, r11 = sz * sy * sx + cz * cx, r12 = sz * sy * cx - cz * sx;
		float r20 = -sy, r21 = cy * sx, r22 = cy * cx;
		float[] local = {
			r00 * p.xScale, r01 * p.yScale, r02 * p.zScale, p.x,
			r10 * p.xScale, r11 * p.yScale, r12 * p.zScale, p.y,
			r20 * p.xScale, r21 * p.yScale, r22 * p.zScale, p.z};
		return mul(parent, local);
	}

	static float[] mul(float[] a, float[] b) {
		float[] r = new float[12];
		for (int i = 0; i < 3; i++) {
			for (int j = 0; j < 4; j++) {
				float s = a[i * 4] * b[j] + a[i * 4 + 1] * b[4 + j] + a[i * 4 + 2] * b[8 + j];
				if (j == 3) s += a[i * 4 + 3];
				r[i * 4 + j] = s;
			}
		}
		return r;
	}

	static int lod(double distSq) {
		return distSq < 18 * 18 ? 0 : distSq < 44 * 44 ? 1 : 2;
	}

	// ------------------------------------------------------------------ batches of corners, drawn later in the frame

	/** One draw: the corners worked out at submit time, written to the game's buffer when it draws. */
	static final class Batch implements SubmitNodeCollector.CustomGeometryRenderer {
		float[] buf = new float[8192];
		int end, color, light, overlay;
		UvMapping uv;

		void begin(int color, int light, int overlay, UvMapping uv) {
			this.end = 0; this.color = color; this.light = light; this.overlay = overlay; this.uv = uv;
		}

		/** The tint darkened by a corner's baked shade (alpha kept). */
		static int shaded(int argb, float shade) {
			if (shade >= 0.999f) return argb;
			int a = argb >>> 24, r = (argb >> 16) & 255, g = (argb >> 8) & 255, bl = argb & 255;
			return (a << 24) | (Math.round(r * shade) << 16) | (Math.round(g * shade) << 8) | Math.round(bl * shade);
		}

		void room(int more) {
			if (end + more > buf.length) buf = java.util.Arrays.copyOf(buf, Math.max(buf.length * 2, end + more));
		}

		@Override
		public void render(PoseStack.Pose pose, VertexConsumer vc) {
			VertexConsumer out = uv != null ? uv.wrap(vc) : vc;
			Matrix4f m = pose.pose();
			Matrix3f n = pose.normal();
			float m00 = m.m00(), m01 = m.m01(), m02 = m.m02(), m10 = m.m10(), m11 = m.m11(), m12 = m.m12();
			float m20 = m.m20(), m21 = m.m21(), m22 = m.m22(), m30 = m.m30(), m31 = m.m31(), m32 = m.m32();
			float n00 = n.m00(), n01 = n.m01(), n02 = n.m02(), n10 = n.m10(), n11 = n.m11(), n12 = n.m12(), n20 = n.m20(), n21 = n.m21(), n22 = n.m22();
			float[] b = buf;
			for (int i = 0; i + Skinner.STRIDE <= end; i += Skinner.STRIDE) {
				float x = b[i] / 16f, y = b[i + 1] / 16f, z = b[i + 2] / 16f;
				float px = m00 * x + m10 * y + m20 * z + m30;
				float py = m01 * x + m11 * y + m21 * z + m31;
				float pz = m02 * x + m12 * y + m22 * z + m32;
				float a = b[i + 3], c = b[i + 4], d = b[i + 5];
				float nx = n00 * a + n10 * c + n20 * d, ny = n01 * a + n11 * c + n21 * d, nz = n02 * a + n12 * c + n22 * d;
				float l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
				if (l > 1e-6f) { nx /= l; ny /= l; nz /= l; }
				out.addVertex(px, py, pz, shaded(color, b[i + 8]), b[i + 6], b[i + 7], overlay, light, nx, ny, nz);
			}
		}
	}

	private static final Map<Long, Batch> BATCHES = new HashMap<>();
	private static final Skinner SKINNER = new Skinner();

	static Batch batch(int id, int slot) {
		if (BATCHES.size() > 2048) BATCHES.clear();
		return BATCHES.computeIfAbsent(((long) id << 8) | (slot & 255), k -> new Batch());
	}

	static void add(Batch b, ModelPart part, float[] bone, float[] alt, Role role, boolean right, int lod, float[] angles) {
		for (ModelPart.Cube c : cubes(part)) {
			RestMesh m = mesh(c, role, right, lod);
			if (m.vertexCount == 0) continue;
			b.room(m.vertexCount * Skinner.STRIDE);
			b.end = SKINNER.pose(m, bone, alt, angles, b.buf, b.end);
		}
	}

	static boolean shown(ModelPart p) { return p.visible && !p.skipDraw; }

	// ------------------------------------------------------------------ the player

	/** Replaces the game's drawing of the player model. */
	public static void submitPlayer(PlayerModel model, AvatarRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
	                                RenderType renderType, int light, int overlay, int tint, UvMapping uv, int outline) {
		model.setupAnim(state);
		Skeleton s = SKELETON;
		s.state = state; s.id = state.id; s.lod = lod(state.distanceToCameraSq);
		s.root = place(IDENTITY, model.root());
		s.head = place(s.root, model.head);
		s.body = place(s.root, model.body);
		s.rArm = place(s.root, model.rightArm);
		s.lArm = place(s.root, model.leftArm);
		s.rLeg = place(s.root, model.rightLeg);
		s.lLeg = place(s.root, model.leftLeg);
		angles(state, s.angles);
		current = s;
		armorCalls = 0;

		Batch b = batch(state.id, 0);
		b.begin(tint, light, overlay, uv);
		int lod = s.lod;
		float[] a = s.angles;
		humanavatars.mesh.Pixels px = state.skin != null ? pixels(state.skin.body().texturePath(), lod) : null;
		if (model.head.visible) {
			if (!model.head.skipDraw) add(b, model.head, s.head, s.body, Role.HEAD, false, lod, a);
			if (shown(model.hat)) shell(b, model.hat, place(s.head, model.hat), Role.HEAD_SHELL, false, lod, a, px);
		}
		if (model.body.visible) {
			if (!model.body.skipDraw) add(b, model.body, s.body, null, Role.BODY, false, lod, a);
			if (shown(model.jacket)) shell(b, model.jacket, place(s.body, model.jacket), Role.BODY, false, lod, a, px);
		}
		limb(b, model.rightArm, model.rightSleeve, s.rArm, Role.ARM, Role.ARM_SLEEVE, true, lod, a, px);
		limb(b, model.leftArm, model.leftSleeve, s.lArm, Role.ARM, Role.ARM_SLEEVE, false, lod, a, px);
		limb(b, model.rightLeg, model.rightPants, s.rLeg, Role.LEG, Role.LEG_SHELL, true, lod, a, px);
		limb(b, model.leftLeg, model.leftPants, s.lLeg, Role.LEG, Role.LEG_SHELL, false, lod, a, px);
		if (b.end == 0) return;
		collector.submitCustomGeometry(poseStack, renderType, b);
		if (outline != 0) {
			RenderType o = renderType.outline().orElse(null);
			if (o != null) {
				Batch ob = batch(state.id, 1);
				ob.begin(outline, light, overlay, null);
				ob.room(b.end);
				System.arraycopy(b.buf, 0, ob.buf, 0, b.end);
				ob.end = b.end;
				collector.submitCustomGeometry(poseStack, o, ob);
			}
		}
	}

	private static void limb(Batch b, ModelPart part, ModelPart outerPart, float[] bone, Role inner, Role outer, boolean right, int lod, float[] a,
	                         humanavatars.mesh.Pixels px) {
		if (!part.visible) return;
		if (!part.skipDraw) add(b, part, bone, null, inner, right, lod, a);
		if (shown(outerPart)) shell(b, outerPart, place(bone, outerPart), outer, right, lod, a, px);
	}

	/** The joint angles for this frame: the gait worked out in the model's setupAnim, or a relaxed stance. */
	static void angles(AvatarRenderState state, float[] out) {
		if (HumanAvatars.walk && state instanceof HumanState h) {
			System.arraycopy(h.humanavatars$gait().angles, 0, out, 0, Angles.COUNT);
			return;
		}
		java.util.Arrays.fill(out, 0);
		out[Angles.ELBOW_R] = out[Angles.ELBOW_L] = -0.12f;
		out[Angles.FINGERS_R] = out[Angles.FINGERS_L] = 0.45f;
		out[Angles.THUMB_R] = out[Angles.THUMB_L] = 0.3f;
	}

	// ------------------------------------------------------------------ armour

	/** Draws a piece of armour on the player being drawn, shaped like the body and bent with it. False leaves it to the game. */
	public static boolean submitArmor(Model<?> model, Object state, PoseStack poseStack, OrderedSubmitNodeCollector collector,
	                                  RenderType renderType, int light, int overlay, int tint, UvMapping uv, int outline) {
		Skeleton s = current;
		if (s == null || s.state != state || !(model instanceof HumanoidModel<?> hm) || !HumanAvatars.armor) return false;
		Batch b = batch(s.id, 2 + (armorCalls++ % 200));
		b.begin(tint, light, overlay, uv);
		int lod = Math.max(s.lod, 1);
		float[] a = s.angles;
		if (hm.head.visible) {
			if (!hm.head.skipDraw) add(b, hm.head, s.head, null, Role.HEAD_SHELL, false, lod, a);
			if (shown(hm.hat)) add(b, hm.hat, place(s.head, hm.hat), null, Role.HEAD_SHELL, false, lod, a);
		}
		boolean waist = hm.body.visible && !cubes(hm.body).isEmpty();
		if (hm.body.visible && !hm.body.skipDraw) add(b, hm.body, s.body, null, Role.BODY, false, lod, a);
		if (shown(hm.rightArm)) add(b, hm.rightArm, s.rArm, null, Role.ARM_ARMOR, true, lod, a);
		if (shown(hm.leftArm)) add(b, hm.leftArm, s.lArm, null, Role.ARM_ARMOR, false, lod, a);
		Role legs = waist ? Role.LEG_LEGGINGS : Role.LEG_SHELL;
		if (shown(hm.rightLeg)) add(b, hm.rightLeg, s.rLeg, null, legs, true, lod, a);
		if (shown(hm.leftLeg)) add(b, hm.leftLeg, s.lLeg, null, legs, false, lod, a);
		if (b.end > 0) {
			collector.submitCustomGeometry(poseStack, renderType, b);
			if (outline != 0) {
				RenderType o = renderType.outline().orElse(null);
				if (o != null) {
					Batch ob = batch(s.id, 2 + (armorCalls++ % 200));
					ob.begin(outline, light, overlay, null);
					ob.room(b.end);
					System.arraycopy(b.buf, 0, ob.buf, 0, b.end);
					ob.end = b.end;
					collector.submitCustomGeometry(poseStack, o, ob);
				}
			}
		}
		return true;
	}

	// ------------------------------------------------------------------ first person

	/** The arm and hand seen in first person. False leaves it to the game. */
	public static boolean submitFirstPerson(PlayerModel model, ModelPart arm, PoseStack poseStack, SubmitNodeCollector collector,
	                                        RenderType renderType, int light, int overlay, UvMapping uv, net.minecraft.resources.Identifier skin) {
		if (!HumanAvatars.firstPerson) return false;
		boolean right = arm == model.rightArm;
		if (!right && arm != model.leftArm) return false;
		ModelPart sleeve = right ? model.rightSleeve : model.leftSleeve;
		float[] bone = place(IDENTITY, arm);
		float[] a = HAND.angles;
		java.util.Arrays.fill(a, 0);
		a[Angles.FINGERS_R] = a[Angles.FINGERS_L] = 0.55f;
		a[Angles.THUMB_R] = a[Angles.THUMB_L] = 0.35f;
		Batch b = batch(-7, right ? 0 : 1);
		b.begin(-1, light, overlay, uv);
		if (!arm.skipDraw) add(b, arm, bone, null, Role.ARM, right, 0, a);
		if (shown(sleeve)) shell(b, sleeve, place(bone, sleeve), Role.ARM_SLEEVE, right, 0, a, pixels(skin, 0));
		if (b.end == 0) return false;
		collector.submitCustomGeometry(poseStack, renderType, b);
		return true;
	}

	// ------------------------------------------------------------------ cape and elytra

	private static final Map<ModelPart.Cube, RestMesh> CAPES = new WeakHashMap<>();
	private static final float DEG = (float) (Math.PI / 180);

	/** The soft cape, in place of the game's stiff board. False leaves it to the game. */
	public static boolean submitCape(Model<?> model, Object state, PoseStack poseStack, SubmitNodeCollector collector,
	                                 RenderType renderType, int light, int overlay, int outline) {
		if (!HumanAvatars.softCape || !(model instanceof PlayerModel capeModel) || !(state instanceof AvatarRenderState st)) return false;
		ModelPart body = capeModel.body;
		if (!body.hasChild("cape")) return false;
		ModelPart cape = body.getChild("cape");
		List<ModelPart.Cube> cs = cubes(cape);
		if (cs.isEmpty()) return false;
		capeModel.setupAnim(st);
		float[] bone = place(place(IDENTITY, capeModel.root()), body);
		RestMesh m = CAPES.computeIfAbsent(cs.get(0), c -> humanavatars.mesh.Cape.build(cube(c)));
		float swing = (6.0f + st.capeLean / 2.0f + st.capeFlap) * DEG;
		float side = st.capeLean2 / 2.0f * DEG;
		float ripple = 0.45f * Math.min(1, Math.max(0, st.walkAnimationSpeed));
		Batch b = batch(st.id, 230);
		b.begin(-1, light, overlay, null);
		b.room(m.vertexCount * Skinner.STRIDE);
		b.end = humanavatars.mesh.Cape.pose(m, bone, cape.x, cape.y, cape.z, swing, side, ripple, st.ageInTicks, b.buf, 0);
		collector.submitCustomGeometry(poseStack, renderType, b);
		if (outline != 0) {
			RenderType o = renderType.outline().orElse(null);
			if (o != null) {
				Batch ob = batch(st.id, 231);
				ob.begin(outline, light, overlay, null);
				ob.room(b.end);
				System.arraycopy(b.buf, 0, ob.buf, 0, b.end);
				ob.end = b.end;
				collector.submitCustomGeometry(poseStack, o, ob);
			}
		}
		return true;
	}

	/** Moves the elytra with the body's dip, lean and turn from the walk. True if it pushed the pose (pop it after). */
	public static boolean followBody(Object state, PoseStack poseStack) {
		if (!HumanAvatars.enabled || !HumanAvatars.walk || !(state instanceof AvatarRenderState st) || !(state instanceof HumanState h)) return false;
		Gait.Out g = h.humanavatars$gait();
		if (g.drop == 0 && g.twist == 0 && g.lean == 0) return false;
		float pivot = st.isCrouching ? 3.2f : 0;
		poseStack.pushPose();
		poseStack.translate(0, (pivot + g.drop) / 16f, 0);
		if (g.twist != 0) poseStack.rotate(com.mojang.math.Axis.YP, g.twist);
		if (g.lean != 0) poseStack.rotate(com.mojang.math.Axis.XP, g.lean);
		poseStack.translate(0, -pivot / 16f, 0);
		return true;
	}

	// ------------------------------------------------------------------ the walk, worked out in the model's setupAnim

	/** Adds the human walk to the posed player model and keeps the joint angles on the state. */
	public static void humanise(PlayerModel model, AvatarRenderState state) {
		if (!(state instanceof HumanState h)) return;
		Gait.Out out = h.humanavatars$gait();
		if (!HumanAvatars.enabled || !HumanAvatars.walk) { java.util.Arrays.fill(out.angles, 0); out.drop = 0; return; }
		Gait.In in = IN;
		in.walkPos = state.walkAnimationPos;
		in.walkSpeed = state.walkAnimationSpeed;
		in.age = state.ageInTicks;
		in.swing = state.swingAnimation;
		in.swimAmount = state.swimAmount;
		in.crouching = state.isCrouching;
		in.passenger = state.isPassenger;
		in.fallFlying = state.isFallFlying || state.isVisuallySwimming;
		in.sleeping = state.hasPose(net.minecraft.world.entity.Pose.SLEEPING);
		in.sprinting = h.humanavatars$sprinting();
		in.onGround = h.humanavatars$onGround();
		in.rightSet = set(state.rightArmPose);
		in.leftSet = set(state.leftArmPose);
		in.rightHolding = !state.rightHandItemState.isEmpty();
		in.leftHolding = !state.leftHandItemState.isEmpty();
		boolean swinging = state.swingAnimation > 0;
		net.minecraft.world.entity.HumanoidArm swingArm = null;
		if (swinging && state.currentSwing != null) swingArm = state.currentSwing.hand().asArm(state.mainArm);
		in.rightSwinging = swinging && (swingArm == null || swingArm == net.minecraft.world.entity.HumanoidArm.RIGHT);
		in.leftSwinging = swinging && swingArm == net.minecraft.world.entity.HumanoidArm.LEFT;
		pose(in.legR, model.rightLeg);
		pose(in.legL, model.leftLeg);
		Gait.compute(in, out);

		if (out.legs) { model.rightLeg.xRot = out.hipR; model.leftLeg.xRot = out.hipL; }
		float phi = state.walkAnimationPos * 0.6662f;
		float cut = out.armSwingCut * (float) Math.cos(phi) * Math.min(1, state.walkAnimationSpeed);
		if (cut != 0) {
			if (swingable(state.rightArmPose)) model.rightArm.xRot += cut * (state.rightArmPose == net.minecraft.client.model.HumanoidModel.ArmPose.ITEM ? 0.5f : 1);
			if (swingable(state.leftArmPose)) model.leftArm.xRot -= cut * (state.leftArmPose == net.minecraft.client.model.HumanoidModel.ArmPose.ITEM ? 0.5f : 1);
		}
		if (out.lean != 0) {
			model.body.xRot += out.lean;
			model.rightLeg.z += out.leanShift; model.leftLeg.z += out.leanShift;
		}
		float t = out.twist;
		if (t != 0) {
			model.body.yRot += t;
			float c = (float) Math.cos(t), sn = (float) Math.sin(t);
			for (ModelPart arm : new ModelPart[] {model.rightArm, model.leftArm}) {
				float ax = arm.x, az = arm.z;
				arm.x = ax * c + az * sn; arm.z = -ax * sn + az * c; arm.yRot += t;
			}
		}
		if (out.drop != 0) {
			for (ModelPart p : new ModelPart[] {model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg}) p.y += out.drop;
		}
	}

	private static final Gait.In IN = new Gait.In();

	private static boolean set(net.minecraft.client.model.HumanoidModel.ArmPose p) {
		return p != null && p != net.minecraft.client.model.HumanoidModel.ArmPose.EMPTY && p != net.minecraft.client.model.HumanoidModel.ArmPose.ITEM;
	}

	private static boolean swingable(net.minecraft.client.model.HumanoidModel.ArmPose p) {
		return p == null || p == net.minecraft.client.model.HumanoidModel.ArmPose.EMPTY || p == net.minecraft.client.model.HumanoidModel.ArmPose.ITEM;
	}

	private static void pose(float[] o, ModelPart p) {
		o[0] = p.x; o[1] = p.y; o[2] = p.z; o[3] = p.xRot; o[4] = p.yRot; o[5] = p.zRot;
	}

	/** Bends the hand's place at the elbow, so a held item follows the forearm. Called after the game has moved to the arm. */
	public static void elbow(AvatarRenderState state, net.minecraft.world.entity.HumanoidArm arm, PoseStack poseStack) {
		if (!HumanAvatars.enabled || !(state instanceof HumanState h)) return;
		float e = h.humanavatars$gait().angles[arm == net.minecraft.world.entity.HumanoidArm.RIGHT ? Angles.ELBOW_R : Angles.ELBOW_L];
		if (!HumanAvatars.walk) e = -0.12f;
		if (e == 0) return;
		float py = Parts.ELBOW_Y / 16f;
		poseStack.translate(0, py, 0);
		poseStack.rotate(com.mojang.math.Axis.XP, e);
		poseStack.translate(0, -py, 0);
	}
}
