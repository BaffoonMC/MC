package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.MobRenderer;
import net.minecraft.core.util.helper.MathHelper;
import org.joml.primitives.AABBd;
import org.joml.primitives.AABBdc;
import org.useless.dragonfly.models.entity.BoneTransform;
import org.useless.dragonfly.models.entity.StaticEntityModel;

/**
 * Sack Bearers walk the Bearer's heavy, hunched walk (BearerGait), on top of each one's own built-in pose; the sack
 * rides on its back. The Stout and the Lanky hold their stake near upright as they go and bring it up over their head
 * and down hard to strike; the Hunchback knuckle-walks, its long arms swinging against its legs, and raises both fists
 * to pound the ground.
 */
@Environment(EnvType.CLIENT)
public class MobRendererSackBearer extends MobRenderer<MobSackBearer> {
	private static final String[] FORM = {"hunchback", "stout", "lanky"};
	private static final BearerGait GAIT = new BearerGait();
	private static final java.util.Map<Integer, long[]> SINCE = new java.util.WeakHashMap<>();
	private static final java.util.Map<Integer, long[]> TOSS = new java.util.WeakHashMap<>();
	private static final float[] PHASE = new float[2];

	/** Which part of the throw it is in (0 none, 1 reaching, 2 holding, 3 following through) and how far into it, 0..1. */
	private static float[] throwPhase(MobSackBearer mob) {
		int p = mob.reaching() ? 1 : mob.holdingHead() ? 2 : mob.followingThrough() ? 3 : 0;
		long[] s = TOSS.computeIfAbsent(mob.id, k -> new long[]{0, 0});
		long now = System.nanoTime();
		if (p != s[0]) { s[0] = p; s[1] = now; }
		float secs = (now - s[1]) / 1.0E9F, len = p == 1 ? 0.6F : p == 2 ? 0.4F : 0.4F;
		PHASE[0] = p; PHASE[1] = Math.min(1.0F, secs / len);
		return PHASE;
	}

	/** Its throwing arm, on top of its hanging rest: up and back over its shoulder into the sack, held high, then hurled. */
	private static float throwPose(MobSackBearer mob, long now) {
		float[] ph = throwPhase(mob);
		float k = ph[1], e = k * k * (3.0F - 2.0F * k);
		switch ((int) ph[0]) {
			case 1: return -4.0F * e;                                            // up, over and back down into the sack on its hump
			case 2: return -4.0F + 1.0F * e;                                     // the head out, raised high over its head
			case 3: {                                                            // hurled: fast over and down, then back
				float swing = Math.min(1.0F, k / 0.25F);
				float back = k < 0.25F ? 0.0F : (k - 0.25F) / 0.75F;
				return (-3.0F + 2.3F * swing) * (1.0F - back * back * (3.0F - 2.0F * back));   // ends reaching out in front
			}
			default: return 0.0F;
		}
	}

	public MobRendererSackBearer() {
		super(1.3F);
		for (String f : FORM) this.setModel(f, "geometry.btavillagers.sack_bearer_" + f, 0.0D);
	}

	@Override
	public void loadEntityTexture(MobSackBearer mob) {
		this.renderDispatcher.textureManager.loadTexture("/assets/btavillagers/textures/entity/sack_bearer/"
			+ mob.form() + "_" + mob.headVariant() + "_" + mob.trophy() + ".png").bind();
	}

	@Override
	public AABBdc entityViewBox(MobSackBearer mob) {                    // its arms, its stake and its sack reach past its feet
		return new AABBd(mob.x - 2.6, mob.y - 0.2, mob.z - 2.6, mob.x + 2.6, mob.y + 5.2, mob.z + 2.6);
	}

	@Override
	protected StaticEntityModel getAndSetupModelForLayer(MobSackBearer mob, float partialTick, float scale, int layer) {
		int f = mob.form();
		StaticEntityModel model = this.getModel(FORM[f]);
		model.resetBones();
		float limb = this.getLimbSwing(mob, partialTick), amt = Math.min(1.0F, this.getLimbYaw(mob, partialTick));
		float t = mob.tickCount + partialTick;
		BearerGait g = GAIT.set(limb, amt, t);
		BoneTransform w = model.getTransform("waist"), hips = model.getTransform("hips"), torso = model.getTransform("torso");
		BoneTransform head = model.getTransform("head"), stake = model.getTransform("stake"), sack = model.getTransform("sack");
		BoneTransform rl = model.getTransform("rightLeg"), ll = model.getTransform("leftLeg");
		BoneTransform ra = model.getTransform("rightArm"), la = model.getTransform("leftArm");
		float stride = f == MobSackBearer.LANKY ? 0.75F : f == MobSackBearer.STOUT ? 1.15F : 1.0F;   // long legs swing less far
		if (w != null) w.posY = g.waistY;
		if (rl != null) rl.rotX = g.legR * stride;
		if (ll != null) ll.rotX = g.legL * stride;
		if (hips != null) { hips.posY = g.torsoY * 0.5; hips.rotY = g.hipYaw; hips.rotZ = g.hipRoll; }
		if (torso != null) { torso.posY = g.torsoY; torso.rotX = g.torsoPitch; torso.rotY = g.torsoYaw; torso.rotZ = g.torsoRoll; }
		if (sack != null) sack.rotX = -0.4F * g.torsoPitch + MathHelper.sin(limb * 0.9F) * 0.03F * amt;   // the load settling a beat late
		if (head != null) {
			float yaw = Math.max(-0.7F, Math.min(0.7F, this.getHeadYaw(mob, partialTick) - this.getBodyYaw(mob, partialTick)));
			float pitch = Math.max(-0.4F, Math.min(0.4F, this.getHeadPitch(mob, partialTick)));
			head.rotY = g.headYaw + yaw;
			head.rotX = g.headPitch + pitch * 0.5F;
			head.rotZ = g.headRoll;
		}
		// the strike: up over its head while it winds up, then down hard, past where it started, and back
		long[] st = SINCE.computeIfAbsent(mob.id, k -> new long[]{0, 0, 0});
		boolean wind = mob.windingUp();
		long now = System.nanoTime();
		if (wind && st[0] == 0) st[1] = now;
		if (!wind && st[0] == 1) st[2] = now;
		st[0] = wind ? 1 : 0;
		float raise = 0.0F;
		if (wind) raise = Math.min(1.0F, (now - st[1]) / 1.0E9F / 0.6F);
		else {
			float since = (now - st[2]) / 1.0E9F;
			if (st[2] != 0 && since < 0.35F) raise = since < 0.12F ? 1.0F - since / 0.12F * 1.4F : -0.4F * (1.0F - (since - 0.12F) / 0.23F);
		}
		if (f == MobSackBearer.HUNCHBACK) {
			// knuckle-walking: each arm swings with the opposite leg; both fists come up together to pound
			float c = MathHelper.cos(limb * 0.45F);
			float throwArm = throwPose(mob, now);
			if (ra != null) ra.rotX = -c * 0.45F * amt * (throwArm == 0.0F ? 1.0F : 0.0F) - 1.5F * raise + throwArm;
			if (la != null) la.rotX = c * 0.45F * amt - 1.5F * raise;
			BoneTransform held = model.getTransform("held");                     // the head in its hand, once it is out
			if (held != null) held.visible = mob.holdingHead() || mob.reaching() && throwPhase(mob)[1] > 0.6F;
		} else {
			if (ra != null) ra.rotX = g.armR - 1.9F * raise + MathHelper.sin(t * 0.05F) * 0.03F;
			if (la != null) { la.rotX = g.armL; la.rotZ = g.armLRoll; }
			if (stake != null) stake.rotX = g.stake;
		}
		return model;
	}
}
