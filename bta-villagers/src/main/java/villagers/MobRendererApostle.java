package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.MobRendererBiped;
import net.minecraft.core.util.helper.MathHelper;
import org.useless.dragonfly.models.entity.BoneTransform;
import org.useless.dragonfly.models.entity.StaticEntityModel;

/**
 * The Apostle, beta pass (tools/apostle_beta.py): moved the way a beta mob moves. Legs swing on a plain sine, the
 * staff arm swings a little against them, the head turns to look at you and nothing else moves. The plank snaps to
 * where his guard is - up over his face, or down (lowered to peek, or let fall when he's tired) - with no easing.
 * Striking, the staff chops down; hooking, it goes up over his head and then out flat; shoving, the plank is drawn
 * in and driven out; rallying, it goes up high. All of them straight moves, start to end.
 */
@Environment(EnvType.CLIENT)
public class MobRendererApostle extends MobRendererBiped<MobApostle> {
	private static final float REST_R = (float) Math.toRadians(-20.0), REST_L = (float) Math.toRadians(-45.0);
	private static final java.util.Map<Integer, long[]> SINCE = new java.util.WeakHashMap<>();
	/** Where the plank arm goes for each guard: MID, HIGH, LOW, PEEK (lowered), TIRED (lowered). */
	private static final float[] GUARD_ARM = {0.0F, -1.1F, 0.38F, 0.38F, 0.38F};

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

	private static float lin(float u) { return Math.max(0.0F, Math.min(1.0F, u)); }

	@Override
	protected StaticEntityModel setupAnimations(MobApostle mob, StaticEntityModel model, float partialTick, int layer) {
		model = super.setupAnimations(mob, model, partialTick, layer);
		boolean body = mob.hasShield();
		show(model, "corpse", body);
		show(model, "corpseHead", body);
		int arrows = body ? mob.stuckArrows() : 0;
		for (int i = 0; i < 8; i++) show(model, "arrow" + i, i < arrows);
		BoneTransform rl = model.getTransform("rightLeg"), ll = model.getTransform("leftLeg");
		BoneTransform ra = model.getTransform("rightArm"), la = model.getTransform("leftArm");
		BoneTransform shield = model.getTransform("shield"), staff = model.getTransform("staff");
		float limb = this.getLimbSwing(mob, partialTick), amt = Math.min(1.0F, this.getLimbYaw(mob, partialTick));
		float c = MathHelper.cos(limb * 0.6662F);
		// legs: the biped's plain swing, a little shorter for legs this long
		if (rl != null) { rl.rotX = c * 1.0F * amt; rl.rotY = 0; rl.rotZ = 0; }
		if (ll != null) { ll.rotX = -c * 1.0F * amt; ll.rotY = 0; ll.rotZ = 0; }
		float[] p = phases(mob);
		// the staff arm swings against the legs; the staff turns with it, nothing more
		float r = REST_R - c * 0.35F * amt, s = 0.0F;
		float up = (float) Math.toRadians(-150.0), out = (float) Math.toRadians(-75.0);
		float sUp = (float) Math.toRadians(100.0), sOut = (float) Math.toRadians(145.0);
		if (p[5] >= 0.0F) {                                                                          // a chop
			float k = MathHelper.sin(lin(p[5] / 0.4F) * (float) Math.PI);
			r -= 1.3F * k; s = 1.8F * 1.3F * k;
		}
		if (p[2] >= 0.0F) { float u = lin(p[2] / 0.5F); r = REST_R + (up - REST_R) * u; s = sUp * u; }   // up and back...
		if (p[3] >= 0.0F) {                                                                          // ...out flat, and back
			if (p[3] < 0.12F) { float e = lin(p[3] / 0.12F); r = up + (out - up) * e; s = sUp + (sOut - sUp) * e; }
			else { float back = lin((p[3] - 0.25F) / 0.4F); r = out + (REST_R - out) * back; s = sOut * (1.0F - back); }
		}
		if (ra != null) { ra.rotX = r; ra.rotY = 0; ra.rotZ = 0; }
		if (staff != null) { staff.rotX = s; staff.rotY = 0; staff.rotZ = 0; }
		// the plank arm: snapped to the guard, the plank kept upright
		float l = REST_L + GUARD_ARM[Math.max(0, Math.min(4, mob.guard()))];
		float push = 0.0F;
		if (p[0] >= 0.0F) l = REST_L + 0.4F * lin(p[0] / 0.4F);                                       // drawn in...
		if (p[1] >= 0.0F) { float u = lin(p[1] / 0.1F) * (1.0F - lin((p[1] - 0.15F) / 0.3F)); l = REST_L + 0.4F - 0.9F * u; push = 6.0F * u; }   // ...driven out
		if (p[4] >= 0.0F) l = REST_L + ((float) Math.toRadians(-155.0) - REST_L) * lin(p[4] / 0.6F);   // held up high
		if (la != null) { la.rotX = l; la.rotY = 0; la.rotZ = 0; }
		if (shield != null) { shield.rotX = -(l - REST_L); shield.rotY = 0; shield.rotZ = 0; shield.posZ = -push; }
		return model;
	}
}
