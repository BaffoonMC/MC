package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.MobRenderer;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.client.render.texture.TextureBuffered;
import net.minecraft.core.util.helper.MathHelper;
import org.useless.dragonfly.models.entity.BoneTransform;
import org.useless.dragonfly.models.entity.StaticEntityModel;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;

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

	// per rank, per classic villager face: the rank's robes with that villager's own head and hands
	private TextureBuffered[][] classic;

	/**
	 * When the classic villager textures were found in the player's game (see VanillaTextures), a cultist wears a real
	 * villager's face - the same ones the villagers around it have - under its hood, and that villager's hands.
	 * Which face is picked from the mob's id, so a group of cultists has a mix of them.
	 */
	@Override
	public void loadEntityTexture(MobCultist mob) {
		BufferedImage[] faces = VanillaTextures.images;
		if (faces != null) {
			try {
				if (classic == null) {
					TextureBuffered[][] made = new TextureBuffered[3][faces.length];
					for (int rank = 0; rank < 3; rank++) {
						BufferedImage robe;
						try (InputStream in = MobRendererCultist.class.getResourceAsStream("/assets/btavillagers/textures/entity/cultist/" + rank + ".png")) {
							robe = ImageIO.read(in);
						}
						for (int f = 0; f < faces.length; f++)
							made[rank][f] = this.renderDispatcher.textureManager.loadBufferedTexture(dress(robe, faces[f]));
					}
					classic = made;
				}
				TextureBuffered[] byFace = classic[mob.rank()];
				this.renderDispatcher.textureManager.bindTexture(byFace[Math.floorMod(mob.id, byFace.length)]);
				return;
			} catch (Throwable t) {
				VanillaTextures.images = null;
				Villagers.LOG.warn("Villagers: couldn't give the cultists the classic faces: {}", t.toString());
			}
		}
		super.loadEntityTexture(mob);
	}

	/** The robe skin, with the villager's head and nose (0,0 to 32,18) and the bare hands of its folded arms. */
	private static BufferedImage dress(BufferedImage robe, BufferedImage villager) {
		BufferedImage img = new BufferedImage(robe.getWidth(), robe.getHeight(), BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < robe.getHeight(); y++)
			for (int x = 0; x < robe.getWidth(); x++) img.setRGB(x, y, robe.getRGB(x, y));
		for (int y = 0; y < 18; y++)
			for (int x = 0; x < 32; x++) img.setRGB(x, y, villager.getRGB(x, y));
		for (int y = 38; y < 46; y++)                                 // the hands, unless there's blood on them
			for (int x = 40; x < 64; x++) {
				int r = robe.getRGB(x, y), v = villager.getRGB(x, y);
				if ((v >>> 24) == 0 || !skin(v) || !skin(r)) continue;
				img.setRGB(x, y, v);
			}
		return img;
	}

	private static boolean skin(int p) {
		int r = (p >> 16) & 255, g = (p >> 8) & 255, b = p & 255;
		return r > 110 && r - g > 25 && r - g < 80 && g - b > 8 && g - b < 50;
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
