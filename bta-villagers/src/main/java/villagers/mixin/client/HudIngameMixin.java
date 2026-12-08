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
		MobSphere boss = SphereDread.boss();
		if (boss == null || this.mc == null || this.mc.resolution == null || this.fontRenderer == null) return;
		int sw = this.mc.resolution.getScaledWidthScreenCoords();
		int w = 182, cx = sw / 2, x = cx - w / 2, y = 14;
		boolean ritual = boss.isRitual();
		float fill = ritual ? boss.growth()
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
		this.drawStringCenteredShadow(this.fontRenderer, ritual ? "The Sphere stirs..." : "The Sphere",
			cx, 3, ritual ? 0xC9A0E8 : 0xFFB4A8);
	}
}
