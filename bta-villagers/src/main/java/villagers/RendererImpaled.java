package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.MobRendererBiped;
import org.useless.dragonfly.models.entity.BoneTransform;
import org.useless.dragonfly.models.entity.StaticEntityModel;

/** A villager on a stake: the pose is all in the model (impaled_back / impaled_mouth); nothing here moves it. */
@Environment(EnvType.CLIENT)
public class RendererImpaled extends MobRendererBiped<MobImpaled> {
	private static final String[] BODY = {"body", "rightArm", "leftArm", "head", "rightLeg", "leftLeg"};

	public RendererImpaled() {
		super(0.35F);
		this.setModel("back", "geometry.btavillagers.impaled_back", 0.0D);
		this.setModel("mouth", "geometry.btavillagers.impaled_mouth", 0.0D);
	}

	@Override
	protected StaticEntityModel getActiveModel(MobImpaled mob) {
		return this.getModel(mob.throughMouth() ? "mouth" : "back");
	}

	@Override
	public void loadEntityTexture(MobImpaled mob) {
		this.renderDispatcher.textureManager.loadTexture("/assets/btavillagers/textures/entity/impaled/"
			+ Math.min(4, mob.face()) + (mob.throughMouth() ? "_mouth" : "_back") + ".png").bind();
	}

	@Override
	protected StaticEntityModel setupAnimations(MobImpaled mob, StaticEntityModel model, float partialTick, int layer) {
		model = super.setupAnimations(mob, model, partialTick, layer);
		for (String b : new String[]{"waist", "body", "rightArm", "leftArm", "head", "rightLeg", "leftLeg"}) {
			BoneTransform t = model.getTransform(b);                   // undo the biped's looking and walking: it is dead
			if (t == null) continue;
			t.rotX = 0; t.rotY = 0; t.rotZ = 0; t.posX = 0; t.posY = 0; t.posZ = 0;
		}
		boolean bare = mob.bare();
		for (String b : BODY) {
			BoneTransform t = model.getTransform(b);
			if (t != null) t.visible = !bare;
		}
		return model;
	}
}
