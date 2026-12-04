package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.MobRendererBiped;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.client.render.texture.TextureBuffered;
import org.useless.dragonfly.models.entity.StaticEntityModel;

import javax.imageio.ImageIO;
import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;

/**
 * Draws the Defendor: a villager in vanilla iron armour (helmet, chestplate, boots) over his robe, iron sword in
 * the right hand. His head is a villager's: when the classic villager textures were found in the player's own game
 * (see VanillaTextures), it is cut from the same one the villagers wear, so his face is theirs, and his bare hands
 * are tinted to the same skin.
 */
@Environment(EnvType.CLIENT)
public class MobRendererDefendor extends MobRendererBiped<MobDefendor> {
	private static final String OWN = "/assets/btavillagers/textures/entity/defendor/0.png";
	private TextureBuffered[] classic;

	public MobRendererDefendor() {
		super(0.5F);
		this.setModel("main", "geometry.btavillagers.defendor", 0.0D);
	}

	@Override
	public void loadEntityTexture(MobDefendor mob) {
		BufferedImage[] images = VanillaTextures.images;
		if (images != null) {
			try {
				if (classic == null) {
					BufferedImage armour;
					try (InputStream in = MobRendererDefendor.class.getResourceAsStream(OWN)) { armour = ImageIO.read(in); }
					TextureBuffered[] made = new TextureBuffered[images.length];
					for (int i = 0; i < images.length; i++) {
						BufferedImage img = new BufferedImage(armour.getWidth(), armour.getHeight(), BufferedImage.TYPE_INT_ARGB);
						Graphics2D g = img.createGraphics();
						g.drawImage(armour, 0, 0, null);
						g.setComposite(AlphaComposite.Src);
						g.drawImage(images[i].getSubimage(0, 0, 32, 18), 0, 0, null); // head and nose, as the villager has them
						g.dispose();
						tintHands(img, armour, images[i]);
						made[i] = this.renderDispatcher.textureManager.loadBufferedTexture(img);
					}
					classic = made;
				}
				this.renderDispatcher.textureManager.bindTexture(classic[Math.floorMod(mob.getSkinVariant(), classic.length)]);
				return;
			} catch (Throwable t) {
				Villagers.LOG.warn("Villagers: couldn't give the Defendor the classic face: {}", t.toString());
			}
		}
		super.loadEntityTexture(mob);
	}

	// his bare hands: the arm sides' last three rows, and the arm's bottom face
	private static final int[][] HANDS = {{44, 35, 60, 38}, {52, 22, 56, 26}};

	/** Shifts his hands from the mod's skin tone to the classic face's, measured on the cheeks under the eyes. */
	private static void tintHands(BufferedImage img, BufferedImage own, BufferedImage face) {
		int[] want = cheek(face), have = cheek(own);
		for (int[] r : HANDS)
			for (int y = r[1]; y < r[3]; y++)
				for (int x = r[0]; x < r[2]; x++) {
					int p = img.getRGB(x, y);
					if ((p >>> 24) == 0) continue;
					int cr = clamp(((p >> 16) & 255) + want[0] - have[0]);
					int cg = clamp(((p >> 8) & 255) + want[1] - have[1]);
					int cb = clamp((p & 255) + want[2] - have[2]);
					img.setRGB(x, y, (p & 0xFF000000) | (cr << 16) | (cg << 8) | cb);
				}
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

	private static int clamp(int c) { return Math.max(0, Math.min(255, c)); }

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
