package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.MobRendererBiped;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.core.util.helper.MathHelper;
import org.useless.dragonfly.models.entity.BoneTransform;
import org.useless.dragonfly.models.entity.StaticEntityModel;

/**
 * The Blood Priest wears the Flayer's body (free arms) in his own soaked skin, a little taller than the
 * rest of the cult. His hands tell you what is coming: open at his sides when idle; right arm hauled
 * back then thrown forward for a bolt; left arm punched straight out for the hook, and held there
 * while the line is out; both arms overhead to call the Filth.
 */
@Environment(EnvType.CLIENT)
public class MobRendererBloodPriest extends MobRendererBiped<MobBloodPriest> {
	private static final java.util.Map<Integer, long[]> SINCE = new java.util.WeakHashMap<>();

	public MobRendererBloodPriest() {
		super(0.55F);
		this.setModel("main", "geometry.btavillagers.flayer", 0.0D);
	}

	@Override
	protected StaticEntityModel getActiveModel(MobBloodPriest mob) {
		return this.getModel("main");
	}

	@Override
	public void loadEntityTexture(MobBloodPriest mob) {
		this.renderDispatcher.textureManager.loadTexture("/assets/btavillagers/textures/entity/cultist/blood_priest.png").bind();
	}

	@Override
	protected void preRenderTransform(MobBloodPriest mob, double x, double y, double z, float yaw, float partialTick) {
		super.preRenderTransform(mob, x, y, z, yaw, partialTick);
		GLRenderer.modelM4f().scale(1.04F);
	}

	@Override
	protected StaticEntityModel setupAnimations(MobBloodPriest mob, StaticEntityModel model, float partialTick, int layer) {
		model = super.setupAnimations(mob, model, partialTick, layer);
		BoneTransform right = model.getTransform("rightArm"), left = model.getTransform("leftArm");
		if (right == null || left == null) return model;
		float t = mob.tickCount + partialTick;
		int cast = mob.casting();
		// how long he has held this pose, in seconds (kept here: the variant arrives without a clock)
		long[] st = SINCE.computeIfAbsent(mob.id, k -> new long[]{-1, 0});
		if (st[0] != cast) { st[0] = cast; st[1] = System.nanoTime(); }
		float held = (System.nanoTime() - st[1]) / 1.0E9F;
		float breathe = MathHelper.sin(t * 0.07F) * 0.05F;
		// idle: arms a little away from the body, hands open and forward, fingers working
		right.rotX = -0.45F + breathe; right.rotY = 0.0F; right.rotZ = 0.28F;
		left.rotX = -0.45F - breathe; left.rotY = 0.0F; left.rotZ = -0.28F;
		if (cast == MobBloodPriest.BOLT) {
			float p = Math.min(1.0F, held / 0.6F);
			float back = p < 0.75F ? p / 0.75F : 1.0F - (p - 0.75F) / 0.25F * 1.6F;       // hauled back, then thrown
			right.rotX = -1.5F - 1.35F * back; right.rotZ = 0.1F;
		} else if (cast == MobBloodPriest.HOOK || mob.hookOut()) {
			float p = Math.min(1.0F, held / 0.5F);
			left.rotX = -1.57F * (0.3F + 0.7F * p) + MathHelper.sin(t * 0.9F) * 0.03F; left.rotZ = 0.0F; left.rotY = 0.1F;
			right.rotX = 0.35F; right.rotZ = 0.2F;                                           // the other hand braced behind
		} else if (cast == MobBloodPriest.SUMMON) {
			float p = Math.min(1.0F, held / 0.7F);
			right.rotX = -0.45F - 2.4F * p + MathHelper.sin(t * 0.3F) * 0.08F; right.rotZ = 0.28F - 0.05F * p;
			left.rotX = -0.45F - 2.4F * p + MathHelper.sin(t * 0.3F + 1.0F) * 0.08F; left.rotZ = -0.28F + 0.05F * p;
			BoneTransform head = model.getTransform("head");
			if (head != null) head.rotX -= 0.35F * p;                                        // face turned up
		}
		return model;
	}
}
