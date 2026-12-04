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
 * Draws the Defendor: a villager guard in iron (breastplate over his robe, shoulder guards, gauntlets, greaves),
 * iron sword in the right hand. His head is a villager's: when the classic villager textures were found in the
 * player's own game (see VanillaTextures), it is cut from the same one the villagers wear, so his face is theirs.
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
						BufferedImage img = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
						Graphics2D g = img.createGraphics();
						g.drawImage(armour, 0, 0, null);
						g.setComposite(AlphaComposite.Src);
						g.drawImage(images[i].getSubimage(0, 0, 32, 18), 0, 0, null); // head and nose, as the villager has them
						g.dispose();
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
