package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.MobRenderer;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.core.util.helper.MathHelper;
import org.useless.dragonfly.models.entity.BoneTransform;
import org.useless.dragonfly.models.entity.StaticEntityModel;

/**
 * Draws a cultist: the villager model with a hood, and its rank's things - the acolyte's candle, the Flayer's knife,
 * the High Priest's peaked hood and the little Sphere bobbing above his head. Skins are textures/entity/cultist/.
 */
@Environment(EnvType.CLIENT)
public class MobRendererCultist extends MobRenderer<MobCultist> {
	public MobRendererCultist() {
		super(0.5F);
		this.setModel("main", "geometry.btavillagers.cultist", 0.0D);
	}

	@Override
	protected void preRenderTransform(MobCultist mob, double x, double y, double z, float yaw, float partialTick) {
		super.preRenderTransform(mob, x, y, z, yaw, partialTick);
		GLRenderer.modelM4f().scale(0.9375F);
	}

	private static void show(StaticEntityModel model, String bone, boolean visible) {
		BoneTransform t = model.getTransform(bone);
		if (t != null) t.visible = visible;
	}

	@Override
	protected StaticEntityModel getAndSetupModelForLayer(MobCultist mob, float partialTick, float scale, int layer) {
		StaticEntityModel model = this.getModel("main");
		model.resetBones();
		BoneTransform head = model.getTransform("head");
		BoneTransform right = model.getTransform("rightLeg");
		BoneTransform left = model.getTransform("leftLeg");
		float bodyYaw = this.getBodyYaw(mob, partialTick);
		if (head != null) {
			head.rotY = this.getHeadYaw(mob, partialTick) - bodyYaw;
			head.rotX = this.getHeadPitch(mob, partialTick);
		}
		float swing = this.getLimbSwing(mob, partialTick), amount = this.getLimbYaw(mob, partialTick);
		if (right != null) right.rotX = MathHelper.cos(swing * 0.6662F) * 1.4F * amount;
		if (left != null) left.rotX = MathHelper.cos(swing * 0.6662F + 3.1415927F) * 1.4F * amount;
		int rank = mob.rank();
		show(model, "candle", rank == MobCultist.ACOLYTE);
		show(model, "knife", rank == MobCultist.FLAYER);
		show(model, "peak", rank == MobCultist.PRIEST);
		show(model, "orb", rank == MobCultist.PRIEST);
		BoneTransform orb = model.getTransform("orb");
		if (orb != null && rank == MobCultist.PRIEST) {               // the little Sphere bobs and turns above him
			float t = mob.tickCount + partialTick;
			orb.posY = MathHelper.sin(t * 0.08F) * 1.2F;
			orb.rotY = t * 0.05F;
		}
		return model;
	}
}
