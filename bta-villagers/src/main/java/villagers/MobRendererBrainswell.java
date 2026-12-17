package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.MobRendererBiped;
import net.minecraft.core.util.helper.MathHelper;
import org.useless.dragonfly.models.entity.BoneTransform;
import org.useless.dragonfly.models.entity.StaticEntityModel;

/**
 * The Brainswell: its brain throbbing slowly as it walks, its head lolling under the weight. Swelling, it clutches
 * its temples while the brain bulges and the blister on top grows, beating faster; then the blister pops - gone, the
 * brain shuddering - and slowly fills again.
 */
@Environment(EnvType.CLIENT)
public class MobRendererBrainswell extends MobRendererBiped<MobBrainswell> {
	private static final java.util.Map<Integer, long[]> SINCE = new java.util.WeakHashMap<>();

	public MobRendererBrainswell() {
		super(0.5F);
		this.setModel("main", "geometry.btavillagers.brainswell", 0.0D);
	}

	@Override
	protected StaticEntityModel getActiveModel(MobBrainswell mob) { return this.getModel("main"); }

	@Override
	public void loadEntityTexture(MobBrainswell mob) {
		this.renderDispatcher.textureManager.loadTexture("/assets/btavillagers/textures/entity/brainswell.png").bind();
	}

	@Override
	protected StaticEntityModel setupAnimations(MobBrainswell mob, StaticEntityModel model, float partialTick, int layer) {
		model = super.setupAnimations(mob, model, partialTick, layer);
		float t = mob.tickCount + partialTick;
		int st = mob.brainState();
		long[] s = SINCE.computeIfAbsent(mob.id, k -> new long[]{-1, 0});
		long now = System.nanoTime();
		if (s[0] != st) { s[0] = st; s[1] = now; }
		float secs = (now - s[1]) / 1.0E9F;
		BoneTransform brain = model.getTransform("brain"), blister = model.getTransform("blister"), head = model.getTransform("head");
		float throb, grow = 1.0F;
		boolean showBlister = true;
		if (st == MobBrainswell.SWELL) {
			float k = Math.min(1.0F, secs / 1.3F);                         // 26 ticks
			float rate = 0.25F + 0.9F * k;                                   // beating faster as it fills
			throb = 1.0F + 0.1F * k + (0.03F + 0.05F * k) * Math.abs(MathHelper.sin(t * rate));
			grow = 1.0F + 1.3F * k * k;
			BoneTransform r = model.getTransform("rightArm"), l = model.getTransform("leftArm");   // hands to its temples
			float e = Math.min(1.0F, secs / 0.3F);
			if (r != null) { r.rotX = -2.55F * e; r.rotY = 0.0F; r.rotZ = -0.5F * e; }
			if (l != null) { l.rotX = -2.55F * e; l.rotY = 0.0F; l.rotZ = 0.5F * e; }
		} else if (st == MobBrainswell.POPPED) {
			showBlister = secs > 0.9F;                                       // spent, then a new one rising
			grow = showBlister ? Math.min(1.0F, (secs - 0.9F) / 0.3F) * 0.6F + 0.4F : 1.0F;
			throb = 1.0F + 0.08F * (float) Math.exp(-secs * 6.0F) * MathHelper.sin(secs * 60.0F);   // the shudder
		} else {
			throb = 1.0F + 0.025F * MathHelper.sin(t * 0.18F);
		}
		if (brain != null) { brain.scaleX = throb; brain.scaleY = throb; brain.scaleZ = throb; }
		if (blister != null) {
			blister.visible = showBlister;
			blister.scaleX = grow; blister.scaleY = grow; blister.scaleZ = grow;
		}
		if (head != null) head.rotZ += MathHelper.sin(t * 0.05F) * 0.06F;      // lolling under the weight
		return model;
	}
}
