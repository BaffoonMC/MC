package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.MobRendererBiped;
import net.minecraft.client.render.renderer.GLRenderer;
import org.useless.dragonfly.models.entity.StaticEntityModel;

/** Draws the Defendor: a villager guard in iron (helm, breastplate over his robe, shoulder guards, gauntlets, greaves), iron sword in the right hand. */
@Environment(EnvType.CLIENT)
public class MobRendererDefendor extends MobRendererBiped<MobDefendor> {
	public MobRendererDefendor() {
		super(0.5F);
		this.setModel("main", "geometry.btavillagers.defendor", 0.0D);
	}

	@Override
	protected StaticEntityModel getActiveModel(MobDefendor mob) {
		return this.getModel("main");
	}

	/** Same stature as the other villagers: 15/16 size, just under two blocks. */
	@Override
	protected void preRenderTransform(MobDefendor mob, double x, double y, double z, float yaw, float partialTick) {
		super.preRenderTransform(mob, x, y, z, yaw, partialTick);
		GLRenderer.modelM4f().scale(0.9375F);
	}
}
