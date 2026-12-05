package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.MobRenderer;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.core.util.helper.MathHelper;
import org.useless.dragonfly.models.entity.BoneTransform;
import org.useless.dragonfly.models.entity.StaticEntityModel;

/**
 * Draws the Sphere: a ball of stitched flesh that turns slowly and pulses like a heart. While the ritual runs it is
 * drawn small and swells with the chant (the growth rides in the skin variant); awake it is full-size and wears the
 * open-eyed skin.
 */
@Environment(EnvType.CLIENT)
public class MobRendererSphere extends MobRenderer<MobSphere> {
	private static final String TEX = "/assets/btavillagers/textures/entity/sphere/";

	public MobRendererSphere() {
		super(1.2F);
		this.setModel("main", "geometry.btavillagers.sphere", 0.0D);
	}

	@Override
	public void loadEntityTexture(MobSphere mob) {
		this.renderDispatcher.textureManager.loadTexture(TEX + (mob.isRitual() ? "0" : "1") + ".png").bind();
	}

	@Override
	protected void preRenderTransform(MobSphere mob, double x, double y, double z, float yaw, float partialTick) {
		super.preRenderTransform(mob, x, y, z, yaw, partialTick);
		float s = mob.isRitual() ? 0.08F + 0.92F * mob.growth() : 1.0F;
		GLRenderer.modelM4f().scale(s);
	}

	@Override
	protected StaticEntityModel getAndSetupModelForLayer(MobSphere mob, float partialTick, float scale, int layer) {
		StaticEntityModel model = this.getModel("main");
		model.resetBones();
		BoneTransform core = model.getTransform("core");
		if (core != null) {
			float t = mob.tickCount + partialTick;
			core.rotY = t * (mob.isRitual() ? 0.012F : 0.03F);                 // it never stops turning
			double pulse = 1.0 + (mob.isRitual() ? 0.02 : 0.045) * MathHelper.sin(t * 0.18F);   // and never stops beating
			core.scaleX = pulse; core.scaleY = pulse; core.scaleZ = pulse;
		}
		return model;
	}
}
