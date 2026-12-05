package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.MobRendererBiped;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.client.render.texture.TextureBuffered;
import net.minecraft.core.util.helper.MathHelper;
import org.useless.dragonfly.models.entity.BoneTransform;
import org.useless.dragonfly.models.entity.StaticEntityModel;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;

/**
 * Draws a cultist with the game's own biped animation (head turning, walking, held items), like the Defendor.
 * Acolytes and High Priests wear the robed model (geometry.btavillagers.cultist): arms folded, hood up - the priest
 * with a peak and the little Sphere bobbing over him. The Flayer wears the vindicator-like model
 * (geometry.btavillagers.flayer): a long dark coat, arms raised before him, the flaying knife in hand, chopping
 * down when he strikes.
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

	// per rank, per classic villager face: the rank's clothes with that villager's own head and hands
	private TextureBuffered[][] classic;

	/**
	 * When the classic villager textures were found in the player's game (see VanillaTextures), a cultist wears a real
	 * villager's face - the same ones the villagers around it have - and that villager's skin on its hands. Which
	 * face is picked from the mob's id, so a group of cultists has a mix of them.
	 */
	@Override
	public void loadEntityTexture(MobCultist mob) {
		BufferedImage[] faces = VanillaTextures.images;
		if (faces != null) {
			try {
				if (classic == null) {
					TextureBuffered[][] made = new TextureBuffered[3][faces.length];
					for (int rank = 0; rank < 3; rank++) {
						BufferedImage clothes;
						try (InputStream in = MobRendererCultist.class.getResourceAsStream("/assets/btavillagers/textures/entity/cultist/" + rank + ".png")) {
							clothes = ImageIO.read(in);
						}
						for (int f = 0; f < faces.length; f++)
							made[rank][f] = this.renderDispatcher.textureManager.loadBufferedTexture(dress(clothes, faces[f], rank == MobCultist.FLAYER));
					}
					classic = made;
				}
				TextureBuffered[] byFace = classic[mob.rank()];
				this.renderDispatcher.textureManager.bindTexture(byFace[Math.floorMod(mob.id, byFace.length)]);
				return;
			} catch (Throwable e) {
				VanillaTextures.images = null;
				Villagers.LOG.warn("Villagers: couldn't give the cultists the classic faces: {}", e.toString());
			}
		}
		super.loadEntityTexture(mob);
	}

	/** The clothes, with the villager's head and nose (0,0 to 32,18), and its skin tone on the bare hands. */
	private static BufferedImage dress(BufferedImage clothes, BufferedImage villager, boolean flayer) {
		BufferedImage img = new BufferedImage(clothes.getWidth(), clothes.getHeight(), BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < clothes.getHeight(); y++)
			for (int x = 0; x < clothes.getWidth(); x++) img.setRGB(x, y, clothes.getRGB(x, y));
		for (int y = 0; y < 18; y++)
			for (int x = 0; x < 32; x++) img.setRGB(x, y, villager.getRGB(x, y));
		int[] want = cheek(villager), have = cheek(clothes);
		int[][] hands = flayer ? new int[][]{{44, 35, 60, 38}, {52, 22, 56, 26}} : new int[][]{{40, 38, 64, 46}};
		for (int[] r : hands)
			for (int y = r[1]; y < r[3]; y++)
				for (int x = r[0]; x < r[2]; x++) {
					int p = img.getRGB(x, y);
					if ((p >>> 24) == 0 || !skin(p)) continue;              // only bare skin: not cloth, not blood
					int cr = clamp(((p >> 16) & 255) + want[0] - have[0]);
					int cg = clamp(((p >> 8) & 255) + want[1] - have[1]);
					int cb = clamp((p & 255) + want[2] - have[2]);
					img.setRGB(x, y, (p & 0xFF000000) | (cr << 16) | (cg << 8) | cb);
				}
		return img;
	}

	private static int[] cheek(BufferedImage img) {
		int r = 0, g = 0, b = 0, n = 0;
		for (int y = 14; y < 16; y++)
			for (int x = 9; x < 15; x++) {
				int p = img.getRGB(x, y);
				r += (p >> 16) & 255; g += (p >> 8) & 255; b += p & 255; n++;
			}
		return new int[]{r / n, g / n, b / n};
	}

	private static boolean skin(int p) {
		int r = (p >> 16) & 255, g = (p >> 8) & 255, b = p & 255;
		return r > 110 && r - g > 25 && r - g < 80 && g - b > 8 && g - b < 50;
	}

	private static int clamp(int c) { return Math.max(0, Math.min(255, c)); }
}
