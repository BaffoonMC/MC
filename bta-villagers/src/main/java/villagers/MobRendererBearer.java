package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.MobRendererBiped;
import net.minecraft.core.util.helper.MathHelper;
import org.useless.dragonfly.models.entity.BoneTransform;
import org.useless.dragonfly.models.entity.StaticEntityModel;

/**
 * The Bearer's walk is slow, heavy and hunched (see BearerGait); its right arm holds the stake before it, its left hangs.
 * Winding up, the stake comes up over its head; then it comes down hard. Lunging, it levels the stake like a
 * spear, draws back and drives forward behind it. Berserk, both arms thrash.
 */
@Environment(EnvType.CLIENT)
public class MobRendererBearer extends MobRendererBiped<MobBearer> {
	private static final float REST_R = (float) Math.toRadians(-48.0), REST_L = (float) Math.toRadians(-30.0);
	private static final BearerGait GAIT = new BearerGait();
	private static final double[] REIN = new double[6];
	private static final java.util.Map<Integer, long[]> LUNGE = new java.util.WeakHashMap<>();
	private static final java.util.Map<Integer, long[]> SINCE = new java.util.WeakHashMap<>();

	public MobRendererBearer() {
		super(1.3F);
		this.setModel("main", "geometry.btavillagers.bearer", 0.0D);
	}

	@Override
	protected StaticEntityModel getActiveModel(MobBearer mob) {
		return this.getModel("main");
	}

	@Override
	public void loadEntityTexture(MobBearer mob) {
		this.renderDispatcher.textureManager.loadTexture("/assets/btavillagers/textures/entity/bearer/0.png").bind();
	}

	private static void show(StaticEntityModel model, String bone, boolean visible) {
		BoneTransform t = model.getTransform(bone);
		if (t != null) t.visible = visible;
	}

	@Override
	protected StaticEntityModel setupAnimations(MobBearer mob, StaticEntityModel model, float partialTick, int layer) {
		model = super.setupAnimations(mob, model, partialTick, layer);
		boolean reins = mob.passenger instanceof MobBearerRider;           // the reins end in the rider's hands
		show(model, "reinL", reins);
		show(model, "reinR", reins);
		BoneTransform rl = model.getTransform("rightLeg"), ll = model.getTransform("leftLeg");
		BoneTransform ra = model.getTransform("rightArm"), la = model.getTransform("leftArm");
		float limb = this.getLimbSwing(mob, partialTick), amt = this.getLimbYaw(mob, partialTick);
		float t = mob.tickCount + partialTick;
		BearerGait g = GAIT.set(limb, amt, t);                            // MobBearer seats the rider from the same numbers
		BoneTransform w = model.getTransform("waist"), hips = model.getTransform("hips"), torso = model.getTransform("torso");
		BoneTransform head = model.getTransform("head"), stake = model.getTransform("stake");
		if (w != null) { w.posY = g.waistY; w.rotX = 0; w.rotY = 0; w.rotZ = 0; }
		if (rl != null) { rl.rotX = g.legR; rl.rotY = 0; rl.rotZ = 0; }
		if (ll != null) { ll.rotX = g.legL; ll.rotY = 0; ll.rotZ = 0; }
		if (hips != null) { hips.posY = g.torsoY * 0.5; hips.rotX = 0; hips.rotY = g.hipYaw; hips.rotZ = g.hipRoll; }
		if (torso != null) { torso.posY = g.torsoY; torso.rotX = g.torsoPitch; torso.rotY = g.torsoYaw; torso.rotZ = g.torsoRoll; }
		if (head != null) { head.rotX += g.headPitch; head.rotY += g.headYaw; head.rotZ = g.headRoll; }   // on top of where it looks
		BoneTransform saddle = model.getTransform("saddle");                 // level and centred under the rider, however the back heaves
		if (saddle != null) { saddle.rotX = -g.torsoPitch; saddle.rotY = -g.torsoYaw; saddle.rotZ = -g.torsoRoll; saddle.posX = -g.seatX; }
		if (stake != null) { stake.rotX = g.stake; stake.rotY = 0; stake.rotZ = 0; }
		for (int side = -1; side <= 1; side += 2) {                         // each rein taut from his fist to the collar
			BoneTransform rt = model.getTransform(side < 0 ? "reinR" : "reinL");
			if (rt == null) continue;
			g.rein(side, REIN);
			rt.rotX = REIN[0]; rt.rotY = REIN[1]; rt.rotZ = 0;
			rt.scaleZ = REIN[2];
			rt.posX = REIN[3]; rt.posY = REIN[4]; rt.posZ = REIN[5];
		}
		// how long the slam has been winding up, and how long since it came down
		long[] st = SINCE.computeIfAbsent(mob.id, k -> new long[]{0, 0, 0});
		boolean wind = mob.windingUp();
		long now = System.nanoTime();
		if (wind && st[0] == 0) st[1] = now;
		if (!wind && st[0] == 1) st[2] = now;
		st[0] = wind ? 1 : 0;
		float raise = 0.0F;
		if (wind) raise = Math.min(1.0F, (now - st[1]) / 1.0E9F / 0.6F);                    // the stake comes up...
		else {
			float since = (now - st[2]) / 1.0E9F;
			if (st[2] != 0 && since < 0.35F) raise = since < 0.12F ? 1.0F - since / 0.12F * 1.4F : -0.4F * (1.0F - (since - 0.12F) / 0.23F);   // ...and down, past rest, and back
		}
		// the spear lunge: the stake swings down level, pointing at you, the arm draws back; then drives forward
		long[] ls = LUNGE.computeIfAbsent(mob.id, k -> new long[]{0, 0});
		int phase = mob.lungeAiming() ? 1 : mob.lungeThrusting() ? 2 : mob.lungeRecovering() ? 3 : 0;
		if (phase != ls[0]) { ls[0] = phase; ls[1] = now; }
		float ld = (now - ls[1]) / 1.0E9F, level = 0.0F, back = 0.0F, drive = 0.0F;
		if (phase == 1) { level = Math.min(1.0F, ld / 0.35F); back = Math.min(1.0F, ld / 0.7F); }
		else if (phase == 2) { level = 1.0F; back = Math.max(0.0F, 1.0F - ld / 0.08F); drive = Math.min(1.0F, ld / 0.1F); }
		else if (phase == 3) { level = Math.max(0.0F, 1.0F - ld / 0.75F); drive = Math.max(0.0F, 1.0F - ld / 0.55F); }
		level = level * level * (3.0F - 2.0F * level);                                         // eased
		float armLunge = 0.5F * back - 0.65F * drive;
		float armDelta = g.armR - 1.9F * raise + armLunge;
		if (ra != null) {
			ra.rotX = REST_R + armDelta + MathHelper.sin(t * 0.05F) * 0.04F;
			ra.rotY = 0; ra.rotZ = 0;
		}
		if (stake != null && level > 0.0F) {
			// as a spear: tipped over to the horizontal (a little lower as it drives, toward your chest), whatever the arm does
			float spear = (float) Math.toRadians(88.0 + 8.0 * drive) - (g.torsoPitch + armDelta);
			stake.rotX = g.stake + (spear - g.stake) * level;
		}
		if (la != null) {
			la.rotX = REST_L + g.armL;
			la.rotY = 0; la.rotZ = g.armLRoll;
		}
		if (mob.berserkLook()) {                                                               // no one holding the chain
			if (ra != null) ra.rotZ = MathHelper.sin(t * 0.45F) * 0.35F;
			if (la != null) { la.rotX = REST_L - 0.8F + MathHelper.sin(t * 0.5F + 1.3F) * 0.6F; la.rotZ = -0.3F; }
		}
		if (mob.charging() && la != null) la.rotX = REST_L + 0.6F;                           // leaning into the run
		return model;
	}
}
