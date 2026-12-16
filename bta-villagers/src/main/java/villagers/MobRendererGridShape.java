package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.MobRenderer;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.core.util.helper.MathHelper;
import org.useless.dragonfly.models.entity.StaticEntityModel;

/** The Grid's shapes: chrome cones, copper spheres, clay cubes, crimson cylinders, smooth, scaled to their size. */
@Environment(EnvType.CLIENT)
public class MobRendererGridShape extends MobRenderer<MobGridShape> {
	private static final String[] FINISH = {"copper", "chrome", "clay", "crimson"};

	public MobRendererGridShape() {
		super(0.8F);
		this.setModel("box", "geometry.btavillagers.grid_shape", 0.0D);
	}

	@Override
	protected void preRenderTransform(MobGridShape mob, double x, double y, double z, float yaw, float partialTick) {
		super.preRenderTransform(mob, x, y, z, yaw, partialTick);
		float s = mob.size();
		float bob = mob.shape() == MobGridShape.SPHERE ? MathHelper.sin((mob.tickCount + partialTick) * 0.05F) * 0.12F + 0.1F : 0.0F;
		GLRenderer.modelM4f().translate(0.0F, bob * 16.0F, 0.0F).scale(s, s * (mob.shape() == MobGridShape.CONE ? 1.0F : 1.0F), s);
	}

	@Override
	protected StaticEntityModel getAndSetupModelForLayer(MobGridShape mob, float partialTick, float scale, int layer) {
		StaticEntityModel m = SmoothModels.shape(mob.shape(), this.getModel("box"));
		m.resetBones();
		return m;
	}

	@Override
	public void loadEntityTexture(MobGridShape mob) {
		this.renderDispatcher.textureManager.loadTexture("/assets/btavillagers/textures/entity/grid_shape_" + FINISH[mob.shape()] + ".png").bind();
	}

	@Override
	public float getShadowSize(MobGridShape mob) { return mob.size() * 0.5F; }
}
