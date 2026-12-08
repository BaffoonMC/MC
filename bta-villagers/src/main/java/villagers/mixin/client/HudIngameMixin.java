package villagers.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.hud.HudIngame;
import net.minecraft.client.render.font.FontRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import villagers.MobSphere;
import villagers.SphereDread;

/** The Sphere's boss bar, wither-style at the top of the screen: a violet manifestation bar
 *  while the ritual fills it, then its hundred health in red once it wakes. */
@Mixin(HudIngame.class)
public abstract class HudIngameMixin extends Gui {

	@Shadow protected Minecraft mc;
	@Shadow protected FontRenderer fontRenderer;

	@Inject(method = "renderGameOverlay(FZII)V", at = @At("TAIL"))
	private void btavillagers$sphereBossBar(float partialTick, boolean flag, int a, int b, CallbackInfo ci) {
		if (this.mc == null || this.mc.resolution == null || this.fontRenderer == null) return;
		int sw = this.mc.resolution.getScaledWidthScreenCoords();
		int sh = this.mc.resolution.getScaledHeightScreenCoords();
		float lvl = SphereDread.level();
		if (lvl > 0.02F) {                                               // the heartbeat at the edge of sight
			double pulse = 0.5 + 0.5 * Math.sin(System.nanoTime() / 1.0E9 * Math.PI * 2 / 1.05);
			int va = (int) (lvl * (20.0 + 34.0 * pulse));
			this.drawGradientRect(0, 0, sw, sh / 5, (va << 24) | 0x6E0000, 0x006E0000);
			this.drawGradientRect(0, sh * 4 / 5, sw, sh, 0x006E0000, (va << 24) | 0x6E0000);
			this.drawRect(0, 0, sw / 24, sh, ((va / 2) << 24) | 0x6E0000);
			this.drawRect(sw - sw / 24, 0, sw, sh, ((va / 2) << 24) | 0x6E0000);
		}
		float fa = SphereDread.flashAlpha();
		if (fa > 0.0F) {                                                 // the moment the eyes open: white, then red
			this.drawRect(0, 0, sw, sh, ((int) (fa * fa * 185) << 24) | 0xF4ECE4);
			this.drawRect(0, 0, sw, sh, ((int) (fa * 110) << 24) | 0x8E0E0E);
		}
		MobSphere boss = SphereDread.boss();
		if (boss == null) return;
		int w = 182, cx = sw / 2, x = cx - w / 2, y = 14;
		boolean ritual = boss.isRitual();
		boolean dying = boss.getSkinVariant() >= MobSphere.DYING;
		float fill = ritual ? boss.growth()
			: dying ? 0.0F
			: Math.max(0.0F, Math.min(1.0F, boss.getHealth() / (float) boss.getMaxHealth()));
		// the frame, cut from dark flesh
		this.drawRect(x - 2, y - 2, x + w + 2, y + 7, 0xFF160407);
		this.drawRect(x - 1, y - 1, x + w + 1, y + 6, 0xFF2C0709);
		int px = (int) (w * fill);
		if (px > 0) {
			this.drawGradientRect(x, y, x + px, y + 5,
				ritual ? 0xFF8A34A0 : 0xFFC01C1C,
				ritual ? 0xFF3F0E4B : 0xFF5E0808);
		}
		for (int i = 1; i < 10; i++) {                                   // bone ticks
			int tx = x + i * w / 10;
			this.drawRect(tx, y, tx + 1, y + 5, 0x50160407);
		}
		this.drawStringCenteredShadow(this.fontRenderer,
			dying ? "The Sphere unknits..." : ritual ? "The Sphere stirs..." : "The Sphere",
			cx, 3, dying ? 0x9A9A9A : ritual ? 0xC9A0E8 : 0xFFB4A8);
	}
}
