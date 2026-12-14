package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.MobRenderer;
import net.minecraft.core.util.helper.MathHelper;
import org.joml.primitives.AABBd;
import org.joml.primitives.AABBdc;
import org.useless.dragonfly.models.entity.BoneTransform;
import org.useless.dragonfly.models.entity.StaticEntityModel;

/**
 * The cult's blimp (tools/blimp_art.py): the propeller turning at the stern, the gondola swaying a little under the
 * balloon, the wheel turning under the pilot's hands, his head turning to look down over the side. Sinking, it lists and the propeller labours.
 */
@Environment(EnvType.CLIENT)
public class MobRendererBlimp extends MobRenderer<MobBlimp> {
	public MobRendererBlimp() {
		super(2.0F);
		this.setModel("main", "geometry.btavillagers.blimp", 0.0D);
	}

	@Override
	public void loadEntityTexture(MobBlimp mob) {
		this.renderDispatcher.textureManager.loadTexture("/assets/btavillagers/textures/entity/blimp.png").bind();
	}

	@Override
	protected StaticEntityModel getAndSetupModelForLayer(MobBlimp mob, float partialTick, float scale, int layer) {
		StaticEntityModel model = this.getModel("main");
		model.resetBones();
		float t = mob.tickCount + partialTick;
		boolean sink = mob.sinking();
		BoneTransform prop = model.getTransform("propeller"), gondola = model.getTransform("gondola"), balloon = model.getTransform("balloon");
		BoneTransform head = model.getTransform("pilotHead"), helm = model.getTransform("helm");
		if (prop != null) prop.rotZ = t * (sink ? 0.18F : 0.55F);
		if (gondola != null) { gondola.rotZ = MathHelper.sin(t * 0.035F) * 0.035F; gondola.rotX = MathHelper.sin(t * 0.027F + 1.0F) * 0.02F; }
		if (balloon != null) { balloon.rotZ = (sink ? 0.18F : 0.0F) + MathHelper.sin(t * 0.02F) * 0.015F; }
		if (head != null) { head.rotY = MathHelper.sin(t * 0.013F) * 0.6F; head.rotX = 0.35F; }   // peering down over the side
		BoneTransform hatch = model.getTransform("hatch");
		if (hatch != null) {                                                                  // the trapdoor, swung down on its hinge
			float h = mob.hatchO + (mob.hatch - mob.hatchO) * partialTick;
			hatch.rotZ = -1.45F * h * h * (3.0F - 2.0F * h);
		}
		if (helm != null) helm.rotZ = MathHelper.sin(t * 0.021F) * 0.5F;                         // a hand on the wheel, steering
		return model;
	}

	@Override
	public AABBdc entityViewBox(MobBlimp mob) {
		return new AABBd(mob.x - 5.0, mob.y - 1.5, mob.z - 5.0, mob.x + 5.0, mob.y + 6.5, mob.z + 5.0);
	}
}
