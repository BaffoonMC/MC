package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.MobRendererBiped;
import net.minecraft.core.util.helper.MathHelper;
import org.useless.dragonfly.models.entity.BoneTransform;
import org.useless.dragonfly.models.entity.StaticEntityModel;

/**
 * The Apostle (tools/apostle_art.py): the staff upright in his right fist, the body on its plank held out in front
 * in his left, kept upright whatever the arm does. Striking, the staff chops down; hooking, it goes up over his
 * head and then reaches out flat; shoving, the plank is drawn in and driven out; rallying, it goes up high.
 */
@Environment(EnvType.CLIENT)
public class MobRendererApostle extends MobRendererBiped<MobApostle> {
	private static final float REST_R = (float) Math.toRadians(-20.0), REST_L = (float) Math.toRadians(-45.0);
	private static final java.util.Map<Integer, long[]> SINCE = new java.util.WeakHashMap<>();

	public MobRendererApostle() {
		super(1.0F);
		this.setModel("main", "geometry.btavillagers.apostle", 0.0D);
	}

	@Override
	protected StaticEntityModel getActiveModel(MobApostle mob) { return this.getModel("main"); }

	@Override
	public void loadEntityTexture(MobApostle mob) {
		this.renderDispatcher.textureManager.loadTexture("/assets/btavillagers/textures/entity/apostle/" + mob.trade() + "_" + (mob.hasShield() ? mob.shieldState() : 0) + ".png").bind();
	}

	private static void show(StaticEntityModel model, String bone, boolean visible) {
		BoneTransform t = model.getTransform(bone);
		if (t != null) t.visible = visible;
	}

	/** Seconds since each action began (0 bash wind, 1 bash, 2 hook wind, 3 hook, 4 raise, 5 strike), or -1 if it isn't going on. */
	private static float[] phases(MobApostle mob) {
		long[] st = SINCE.computeIfAbsent(mob.id, k -> new long[13]);
		boolean[] on = {mob.bashWinding(), mob.bashing(), mob.hookWinding(), mob.hooking(), mob.raised(), mob.striking()};
		long now = System.nanoTime();
		float[] out = new float[6];
		for (int i = 0; i < 6; i++) {
			if (on[i] && st[i] == 0) st[6 + i] = now;
			st[i] = on[i] ? 1 : 0;
			out[i] = on[i] ? (now - st[6 + i]) / 1.0E9F : -1.0F;
		}
		return out;
	}

	private static float ease(float u) { u = Math.max(0.0F, Math.min(1.0F, u)); return u * u * (3.0F - 2.0F * u); }

	@Override
	protected StaticEntityModel setupAnimations(MobApostle mob, StaticEntityModel model, float partialTick, int layer) {
		model = super.setupAnimations(mob, model, partialTick, layer);
		boolean body = mob.hasShield();
		show(model, "corpse", body);
		show(model, "corpseHead", body);
		show(model, "ropes", body);
		BoneTransform rl = model.getTransform("rightLeg"), ll = model.getTransform("leftLeg");
		BoneTransform ra = model.getTransform("rightArm"), la = model.getTransform("leftArm");
		BoneTransform head = model.getTransform("head"), shield = model.getTransform("shield"), staff = model.getTransform("staff");
		BoneTransform torso = model.getTransform("body"), ch = model.getTransform("corpseHead");
		float limb = this.getLimbSwing(mob, partialTick), amt = Math.min(1.0F, this.getLimbYaw(mob, partialTick));
		float t = mob.tickCount + partialTick;
		float c = MathHelper.cos(limb * 0.5F);
		// a long, slow stride, stooped
		if (rl != null) { rl.rotX = c * 0.55F * amt; rl.rotY = 0; rl.rotZ = 0; }
		if (ll != null) { ll.rotX = -c * 0.55F * amt; ll.rotY = 0; ll.rotZ = 0; }
		if (torso != null) { torso.rotX = 0.1F + 0.04F * amt * Math.abs(c); torso.rotZ = 0.03F * c * amt; }
		float[] p = phases(mob);
		// the staff arm. Bringing the arm forward would tip an upright staff over backwards, so as he strikes he
		// also turns it in his fist (s), the crook leading: a chop comes down in front of him, and the hook reaches
		// out flat with its barb turned down to catch you
		float r = REST_R + 0.12F * c * amt + MathHelper.sin(t * 0.04F) * 0.03F, s = 0.0F;
		float up = (float) Math.toRadians(-150.0), out = (float) Math.toRadians(-75.0);
		float sUp = (float) Math.toRadians(100.0), sOut = (float) Math.toRadians(145.0);
		if (p[5] >= 0.0F) {                                                                                 // a chop with the staff
			float k = MathHelper.sin(Math.min(1.0F, p[5] / 0.4F) * (float) Math.PI);
			r -= 1.3F * k; s = 1.8F * 1.3F * k;
		}
		if (p[2] >= 0.0F) { float u = ease(p[2] / 0.5F); r = REST_R + (up - REST_R) * u; s = sUp * u; }   // raised up and back...
		if (p[3] >= 0.0F) {                                                                                 // ...whipped out flat, and back
			float u = p[3] / 0.12F, back = ease((p[3] - 0.25F) / 0.4F);
			if (u < 1.0F) { float e = ease(u); r = up + (out - up) * e; s = sUp + (sOut - sUp) * e; }
			else { r = out + (REST_R - out) * back; s = sOut * (1.0F - back); }
		}
		if (ra != null) { ra.rotX = r; ra.rotY = 0; ra.rotZ = 0; }
		if (staff != null) { staff.rotX = s; staff.rotY = 0; staff.rotZ = 0; }
		// the shield arm: the plank kept upright in front of him (its bone undoes whatever the arm adds)
		float l = REST_L + 0.04F * c * amt;
		float push = 0.0F;
		if (p[0] >= 0.0F) { l = REST_L + 0.4F * ease(p[0] / 0.4F); }                                       // drawn in...
		if (p[1] >= 0.0F) { float u = ease(p[1] / 0.1F) * (1.0F - ease((p[1] - 0.15F) / 0.3F)); l = REST_L + 0.4F - 0.9F * u; push = 6.0F * u; }   // ...driven out
		if (p[4] >= 0.0F) l = REST_L + ((float) Math.toRadians(-155.0) - REST_L) * ease(p[4] / 0.6F);       // held up high
		if (la != null) { la.rotX = l; la.rotY = 0; la.rotZ = 0; }
		if (shield != null) { shield.rotX = -(l - REST_L); shield.rotY = 0; shield.rotZ = 0; shield.posZ = -push; }
		if (head != null && p[4] >= 0.0F) head.rotX -= 0.45F * ease(p[4] / 0.6F);                          // looking up at it
		if (ch != null) ch.rotZ = 0.04F * MathHelper.sin(t * 0.09F) + 0.05F * c * amt;                    // the dead head lolls as he walks
		return model;
	}
}
