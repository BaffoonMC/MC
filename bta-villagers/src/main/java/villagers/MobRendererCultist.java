package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.MobRendererBiped;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.core.util.helper.MathHelper;
import org.useless.dragonfly.models.entity.BoneTransform;
import org.useless.dragonfly.models.entity.StaticEntityModel;

/**
 * Draws a cultist with the game's own biped animation (head turning, walking, held items), like the Defendor.
 * Acolytes and High Priests wear the robed model (geometry.btavillagers.cultist): arms folded, hood up - the priest
 * with a peak and the little Sphere bobbing over him. The Flayer wears the vindicator-like model
 * (geometry.btavillagers.flayer): a long dark coat, arms raised before him, the flaying knife in hand, chopping
 * down when he strikes. Their faces are the cult's own - grey, heavy-browed, green-eyed - painted in their skins
 * (textures/entity/cultist/), not the villagers' faces.
 */
@Environment(EnvType.CLIENT)
public class MobRendererCultist extends MobRendererBiped<MobCultist> {
	public MobRendererCultist() {
		super(0.5F);
		this.setModel("main", "geometry.btavillagers.cultist", 0.0D);
		this.setModel("flayer", "geometry.btavillagers.flayer", 0.0D);
	}

	@Override
	protected StaticEntityModel getActiveModel(MobCultist mob) {
		return this.getModel(mob.rank() == MobCultist.FLAYER ? "flayer" : "main");
	}

	@Override
	public void loadEntityTexture(MobCultist mob) {
		// skins 0-2 are the waking faces; 3-5 the same ranks with their eyes fallen shut, worn while chanting
		int skin = mob.rank() + (mob.isChanting() ? 3 : 0);
		this.renderDispatcher.textureManager.loadTexture("/assets/btavillagers/textures/entity/cultist/" + skin + ".png").bind();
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
	protected StaticEntityModel setupAnimations(MobCultist mob, StaticEntityModel model, float partialTick, int layer) {
		model = super.setupAnimations(mob, model, partialTick, layer);
		int rank = mob.rank();
		float t = mob.tickCount + partialTick;
		if (rank == MobCultist.FLAYER) {
			// the vindicator's stance: both arms raised before him, a slight sway as he walks, a chop when he strikes
			BoneTransform right = model.getTransform("rightArm"), left = model.getTransform("leftArm");
			float walk = MathHelper.cos(this.getLimbSwing(mob, partialTick) * 0.6662F) * 0.15F * this.getLimbYaw(mob, partialTick);
			float chop = mob.attackTime > 12 ? MathHelper.sin((20 - mob.attackTime) / 8.0F * 3.1415927F) : 0.0F;
			if (right != null) { right.rotX = -1.25F + walk - chop * 1.1F; right.rotY = -0.12F; right.rotZ = 0.0F; }
			if (left != null) { left.rotX = -1.15F - walk; left.rotY = 0.18F; left.rotZ = 0.0F; }
		} else {
			// in prayer the folded-arm slab is swapped for true arms, stretched overhead and swaying -
			// each cultist on his own beat, so the ring never moves as one
			boolean chant = mob.isChanting();
			show(model, "arms", !chant);
			show(model, "rightArm", chant);
			show(model, "leftArm", chant);
			if (chant) {
				float ph = (Math.floorMod(mob.id, 7)) * 0.9F;
				BoneTransform right = model.getTransform("rightArm"), left = model.getTransform("leftArm");
				if (right != null) {
					right.rotX = -2.85F + MathHelper.sin(t * 0.09F + ph) * 0.16F;
					right.rotY = 0.0F;
					right.rotZ = 0.22F + MathHelper.sin(t * 0.073F + ph) * 0.1F;
				}
				if (left != null) {
					left.rotX = -2.85F + MathHelper.sin(t * 0.09F + ph + 0.9F) * 0.16F;
					left.rotY = 0.0F;
					left.rotZ = -0.22F - MathHelper.sin(t * 0.073F + ph + 0.5F) * 0.1F;
				}
			}
			show(model, "peak", rank == MobCultist.PRIEST);
			show(model, "orb", rank == MobCultist.PRIEST);
			BoneTransform orb = model.getTransform("orb");
			if (orb != null && rank == MobCultist.PRIEST) {           // the little Sphere bobs and turns above him
				orb.posY = MathHelper.sin(t * 0.08F) * 1.2F;
				orb.rotY = t * 0.05F;
			}
		}
		return model;
	}
}
