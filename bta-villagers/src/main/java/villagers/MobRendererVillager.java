package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.MobRenderer;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.client.render.texture.TextureBuffered;
import net.minecraft.core.util.helper.MathHelper;

import java.awt.image.BufferedImage;
import org.useless.dragonfly.models.entity.BoneTransform;
import org.useless.dragonfly.models.entity.StaticEntityModel;

/** Draws the villager: the head turns to look, the legs walk, the arms stay folded (that pose is in the model itself). */
@Environment(EnvType.CLIENT)
public class MobRendererVillager extends MobRenderer<MobVillager> {
	// the classic textures from the player's own game, when they were found (see VanillaTextures)
	private TextureBuffered[] classic;

	@Override
	public void loadEntityTexture(MobVillager mob) {
		if (mob.deadSkin >= 0) {                                       // a body off a stake keeps the face and blood it had there
			this.renderDispatcher.textureManager.loadTexture("/assets/btavillagers/textures/entity/impaled/dead_"
				+ Math.min(4, mob.deadSkin & 7) + ((mob.deadSkin & 8) != 0 ? "_mouth" : "_back") + ".png").bind();
			return;
		}
		BufferedImage[] images = VanillaTextures.images;
		if (images != null) {
			try {
				if (classic == null) {
					TextureBuffered[] made = new TextureBuffered[images.length];
					for (int i = 0; i < images.length; i++) made[i] = this.renderDispatcher.textureManager.loadBufferedTexture(images[i]);
					classic = made;
				}
				this.renderDispatcher.textureManager.bindTexture(classic[mob.profession()]);
				return;
			} catch (Throwable t) {
				VanillaTextures.images = null;      // fall back to the mod's own textures for good
				Villagers.LOG.warn("Villagers: couldn't use the classic textures: {}", t.toString());
			}
		}
		super.loadEntityTexture(mob);
	}

	public MobRendererVillager() {
		super(0.5F);
		this.setModel("main", "geometry.btavillagers.villager", 0.0D);
	}

	/** The classic villager is drawn at 15/16 size, which makes it just under two blocks tall. */
	@Override
	protected void preRenderTransform(MobVillager mob, double x, double y, double z, float yaw, float partialTick) {
		super.preRenderTransform(mob, x, y, z, yaw, partialTick);
		GLRenderer.modelM4f().scale(0.9375F);
		// out cold (sedated, or strapped to the operating table): flat on its back, face up, centred where it lies
		if (mob.lying()) GLRenderer.modelM4f().translate(0.0F, 3.0F, -15.0F).rotateX((float) Math.PI / 2.0F);
	}

	/** A second pass for the week after the ice pick: purple round the eyes. */
	@Override
	protected int maxRenderLayer(MobVillager mob) { return mob.isBruised() && mob.deadSkin < 0 ? 1 : 0; }

	@Override
	protected StaticEntityModel getAndSetupModelForLayer(MobVillager mob, float partialTick, float scale, int layer) {
		StaticEntityModel model = this.getModel("main");
		model.resetBones();
		if (layer == 1) this.renderDispatcher.textureManager.loadTexture("/assets/btavillagers/textures/entity/villager_bruise.png").bind();
		if (mob.lying()) return model;                           // limp: nothing turns
		BoneTransform head = model.getTransform("head");
		BoneTransform right = model.getTransform("rightLeg");
		BoneTransform left = model.getTransform("leftLeg");
		float bodyYaw = this.getBodyYaw(mob, partialTick);
		float headYaw = this.getHeadYaw(mob, partialTick);
		float headPitch = this.getHeadPitch(mob, partialTick);
		float swing = this.getLimbSwing(mob, partialTick);
		float amount = this.getLimbYaw(mob, partialTick);
		// same units as the game's own four-legged renderer: the head takes the angles as they come
		if (head != null) {
			head.rotY = headYaw - bodyYaw;
			head.rotX = headPitch;
		}
		if (right != null) right.rotX = MathHelper.cos(swing * 0.6662F) * 1.4F * amount;
		if (left != null) left.rotX = MathHelper.cos(swing * 0.6662F + 3.1415927F) * 1.4F * amount;
		return model;
	}
}
