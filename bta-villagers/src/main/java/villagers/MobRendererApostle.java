package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.MobRendererBiped;
import net.minecraft.core.util.helper.MathHelper;
import org.useless.dragonfly.models.entity.BoneTransform;
import org.useless.dragonfly.models.entity.StaticEntityModel;

/**
 * The Apostle (tools/apostle_art.py, tools/apostle_outfit.py): he stalks - long slow steps that land with weight,
 * hips and shoulders turning against each other, the robe and the hood's tail swinging a beat behind - with his head
 * held level and still, and standing, tips it slowly to one side and holds it there. The staff upright in his right fist, the body on its plank held out in front
 * in his left, kept upright whatever the arm does. Striking, the staff chops down; hooking, it goes up over his
 * head and then reaches out flat; shoving, the plank is drawn in and driven out; rallying, it goes up high.
 */
@Environment(EnvType.CLIENT)
public class MobRendererApostle extends MobRendererBiped<MobApostle> {
	private static final float REST_R = (float) Math.toRadians(-20.0), REST_L = (float) Math.toRadians(-45.0);
	private static final java.util.Map<Integer, long[]> SINCE = new java.util.WeakHashMap<>();
	/** Each Apostle's plank arm, eased towards where his guard wants it: arm, plank tilt, head, slump. */
	private static final java.util.Map<Integer, float[]> GUARD = new java.util.WeakHashMap<>();
	private static final java.util.Map<Integer, long[]> LAST = new java.util.WeakHashMap<>();
	//                                   arm         plank tilt  head        slump
	private static final float[][] POSE = {{0.0F, 0.0F, 0.0F, 0.0F},        // MID
	                                       {-1.1F, 0.0F, 0.22F, 0.03F},     // HIGH: up over his face, his head ducked behind it
	                                       {0.38F, 0.0F, -0.05F, 0.0F},     // LOW: down over his legs
	                                       {0.42F, 0.08F, -0.12F, -0.03F},  // PEEK: lowered, his head up to look over it
	                                       {0.9F, 0.45F, 0.2F, 0.12F}};     // TIRED: sagging, tipped forward, his head down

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
		int arrows = body ? mob.stuckArrows() : 0;
		for (int i = 0; i < 8; i++) show(model, "arrow" + i, i < arrows);
		BoneTransform rl = model.getTransform("rightLeg"), ll = model.getTransform("leftLeg");
		BoneTransform ra = model.getTransform("rightArm"), la = model.getTransform("leftArm");
		BoneTransform head = model.getTransform("head"), shield = model.getTransform("shield"), staff = model.getTransform("staff");
		BoneTransform torso = model.getTransform("body"), ch = model.getTransform("corpseHead");
		float limb = this.getLimbSwing(mob, partialTick), amt = Math.min(1.0F, this.getLimbYaw(mob, partialTick));
		float a = Math.min(1.0F, amt * 2.2F);                                     // how far into his stride he is (a walk is ~0.4)
		float t = mob.tickCount + partialTick;
		// a slow, long stalk: each step lands with weight, the hips turning and shifting over the planted foot, the
		// shoulders turning against them; his head held level and still through it all, eyes on you
		float ph = limb * 0.42F, c = MathHelper.cos(ph), sn = MathHelper.sin(ph);
		float thud = 0.5F + 0.5F * MathHelper.cos(2.0F * ph - 0.4F);              // peaks as each foot comes down
		float still = 1.0F - a, breathe = MathHelper.sin(t * 0.06F);
		float legR = c * 0.42F * a;
		if (rl != null) { rl.rotX = legR; rl.rotY = 0; rl.rotZ = 0; }
		if (ll != null) { ll.rotX = -legR; ll.rotY = 0; ll.rotZ = 0; }
		BoneTransform waist = model.getTransform("waist");
		float hipYaw = -0.08F * c * a, hipRoll = 0.05F * sn * a;
		if (waist != null) {
			waist.posY = -24.0F * (1.0F - MathHelper.cos(legR)) - 0.7F * a * thud;   // feet kept on the ground, a dip on each step
			waist.rotY = hipYaw; waist.rotZ = hipRoll;
		}
		float lean = 0.13F + 0.07F * a + 0.035F * a * thud + 0.015F * breathe * still;
		float torsoYaw = 0.16F * c * a;
		if (torso != null) {
			torso.rotX = lean; torso.rotY = torsoYaw; torso.rotZ = -0.06F * sn * a;
			torso.posY = 0.35F * breathe * still;
		}
		if (head != null) {                                                       // level and still, whatever his body does
			head.rotX -= (lean - 0.1F) * 0.85F - 0.03F * thud * a;
			head.rotY -= 0.9F * (hipYaw + torsoYaw);
			head.rotZ -= hipRoll - 0.06F * sn * a;
			// standing, now and then his head tips slowly to one side, and holds there, watching
			float tilt = MathHelper.sin(t * 0.017F + mob.id * 1.3F);
			head.rotZ += still * 0.24F * Math.max(0.0F, tilt * tilt * tilt) * (mob.id % 2 == 0 ? 1.0F : -1.0F);
		}
		BoneTransform skirt = model.getTransform("skirt"), tail = model.getTransform("hoodTail");
		if (skirt != null) {                                                      // the robe follows his hips, a beat late
			skirt.rotY = -torsoYaw * 0.7F;
			skirt.rotX = -0.05F * a * Math.abs(c) - 0.02F * a;
			skirt.rotZ = 0.05F * MathHelper.sin(ph - 0.7F) * a;
		}
		if (tail != null) {                                                       // the hood's tail swings behind him
			tail.rotX = 0.14F * a + 0.07F * MathHelper.sin(2.0F * ph - 1.0F) * a + 0.03F * MathHelper.sin(t * 0.05F);
			tail.rotZ = 0.06F * MathHelper.sin(ph - 1.0F) * a;
		}
		float[] p = phases(mob);
		// the staff arm. Bringing the arm forward would tip an upright staff over backwards, so as he strikes he
		// also turns it in his fist (s), the crook leading: a chop comes down in front of him, and the hook reaches
		// out flat with its barb turned down to catch you
		// walking, the staff goes forward with his left foot, and is planted, the tip staying near the ground
		float r = REST_R - 0.2F * c * a + MathHelper.sin(t * 0.04F) * 0.03F * still, s = 0.12F * c * a;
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
		// the guard, eased: quick to go up, slower to come down; tired, his arm shakes
		float[] g = GUARD.computeIfAbsent(mob.id, k -> new float[4]);
		long[] last = LAST.computeIfAbsent(mob.id, k -> new long[]{System.nanoTime()});
		long now = System.nanoTime();
		float dt = Math.min(0.1F, (now - last[0]) / 1.0E9F);
		last[0] = now;
		float[] want = POSE[mob.guard()];
		float rate = mob.guard() == MobApostle.HIGH ? 18.0F : mob.guard() == MobApostle.TIRED ? 6.0F : 9.0F;
		for (int i = 0; i < 4; i++) g[i] += (want[i] - g[i]) * Math.min(1.0F, dt * rate);
		float shake = mob.guard() == MobApostle.TIRED ? 0.04F * MathHelper.sin(t * 2.3F) : 0.0F;
		float l = REST_L + 0.03F * c * a - 0.02F * thud * a + g[0] + shake;
		float push = 0.0F;
		if (p[0] >= 0.0F) { l = REST_L + 0.4F * ease(p[0] / 0.4F); }                                       // drawn in...
		if (p[1] >= 0.0F) { float u = ease(p[1] / 0.1F) * (1.0F - ease((p[1] - 0.15F) / 0.3F)); l = REST_L + 0.4F - 0.9F * u; push = 6.0F * u; }   // ...driven out
		if (p[4] >= 0.0F) l = REST_L + ((float) Math.toRadians(-155.0) - REST_L) * ease(p[4] / 0.6F);       // held up high
		if (la != null) { la.rotX = l; la.rotY = 0; la.rotZ = 0; }
		if (shield != null) { shield.rotX = -(l - REST_L) + g[1]; shield.rotY = 0; shield.rotZ = 0; shield.posZ = -push; }
		if (head != null) head.rotX += g[2];
		if (torso != null) torso.rotX += g[3];
		if (head != null && p[4] >= 0.0F) head.rotX -= 0.45F * ease(p[4] / 0.6F);                          // looking up at it
		if (ch != null) {                                                                                   // the dead head lolls as he walks
			ch.rotZ = 0.04F * MathHelper.sin(t * 0.09F) + 0.12F * sn * a;
			ch.rotX = 0.08F * thud * a;
		}
		return model;
	}
}
