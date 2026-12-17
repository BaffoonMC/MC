package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.MobRenderer;
import org.useless.dragonfly.models.entity.BoneTransform;
import org.useless.dragonfly.models.entity.StaticEntityModel;

/** A thrown villager's head: tumbling end over end through the air; landed, lying on its cheek, staring. */
@Environment(EnvType.CLIENT)
public class MobRendererThrownHead extends MobRenderer<MobThrownHead> {
	public MobRendererThrownHead() {
		super(0.25F);
		this.setModel("main", "geometry.btavillagers.thrown_head", 0.0D);
	}

	@Override
	public void loadEntityTexture(MobThrownHead mob) {
		this.renderDispatcher.textureManager.loadTexture("/assets/btavillagers/textures/entity/thrown_head/" + mob.head() + ".png").bind();
	}

	@Override
	protected StaticEntityModel getAndSetupModelForLayer(MobThrownHead mob, float partialTick, float scale, int layer) {
		StaticEntityModel model = this.getModel("main");
		model.resetBones();
		BoneTransform h = model.getTransform("head");
		if (h != null) {
			if (mob.landed()) { h.rotX = 0.2F; h.rotZ = 1.45F; h.posY = -1.0; }          // fallen over on its side
			else {
				float t = mob.age() + partialTick;
				h.rotX = t * 0.55F;                                                       // end over end
				h.rotZ = t * 0.13F;
			}
		}
		return model;
	}
}
