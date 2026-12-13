package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.MobRendererBiped;
import net.minecraft.core.util.helper.MathHelper;
import org.useless.dragonfly.models.entity.BoneTransform;
import org.useless.dragonfly.models.entity.StaticEntityModel;

/**
 * The Bearer's walk is slow and heavy; its right arm holds the stake planted before it, its left hangs.
 * Winding up, the stake comes up over its head; then it comes down hard. Berserk, both arms thrash.
 */
@Environment(EnvType.CLIENT)
public class MobRendererBearer extends MobRendererBiped<MobBearer> {
	private static final float REST_R = (float) Math.toRadians(-48.0), REST_L = (float) Math.toRadians(-30.0);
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
		float step = MathHelper.cos(limb * 0.45F) * 0.5F * amt;
		if (rl != null) { rl.rotX = step; rl.rotY = 0; rl.rotZ = 0; }
		if (ll != null) { ll.rotX = -step; ll.rotY = 0; ll.rotZ = 0; }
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
		if (ra != null) {
			ra.rotX = REST_R - 1.9F * raise + MathHelper.sin(t * 0.05F) * 0.04F;
			ra.rotY = 0; ra.rotZ = 0;
		}
		if (la != null) {
			la.rotX = REST_L + MathHelper.cos(limb * 0.45F) * 0.25F * amt;
			la.rotY = 0; la.rotZ = 0;
		}
		if (mob.berserkLook()) {                                                               // no one holding the chain
			if (ra != null) ra.rotZ = MathHelper.sin(t * 0.45F) * 0.35F;
			if (la != null) { la.rotX = REST_L - 0.8F + MathHelper.sin(t * 0.5F + 1.3F) * 0.6F; la.rotZ = -0.3F; }
		}
		if (mob.charging() && la != null) la.rotX = REST_L + 0.6F;                           // leaning into the run
		return model;
	}
}
