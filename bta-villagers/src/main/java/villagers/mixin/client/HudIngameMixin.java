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
import villagers.SphereCutscene;
import villagers.SphereDread;
import net.minecraft.client.render.renderer.GLRenderer;

/** The Sphere's boss bar, wither-style at the top of the screen: a violet manifestation bar
 *  while the ritual fills it, then its hundred health in red once it wakes. */
@Mixin(HudIngame.class)
public abstract class HudIngameMixin extends Gui {

	@Shadow protected Minecraft mc;
	@Shadow protected FontRenderer fontRenderer;

	private static long btavillagers$musicStart = 0L;

	/** The theme starts the moment it is made whole, loops while it lives, and stops with it. */
	private void btavillagers$music(MobSphere boss) {
		boolean want = boss != null && !boss.isRitual() && !SphereCutscene.active();   // the theme waits for it to finish speaking
		long now = System.nanoTime();
		if (want && (btavillagers$musicStart == 0L || now - btavillagers$musicStart > 75_500_000_000L)) {
			this.mc.sndManager.playMusic("btavillagers:sphere_theme",
				(float) boss.x, (float) boss.y, (float) boss.z, 1.0F, 1.0F);
			btavillagers$musicStart = now;
		} else if (!want && btavillagers$musicStart != 0L) {
			this.mc.sndManager.stopMusic();
			this.mc.sndManager.resetMusicTicks();
			btavillagers$musicStart = 0L;
		}
	}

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
		float ta = villagers.VillageDread.titleAlpha();                  // walking into an abandoned village
		if (ta > 0.03F) {
			GLRenderer.pushFrame();
			GLRenderer.modelM4f().translate(sw / 2.0F, sh * 0.32F, 0.0F).scale(1.8F, 1.8F, 1.0F);
			this.drawStringCenteredShadow(this.fontRenderer, villagers.VillageDread.TITLE, 0, 0, (Math.max(8, (int) (ta * 230)) << 24) | 0xC9C4BC);
			GLRenderer.popFrame();
		}
		float wake = villagers.ScreenDeathScene.wakeAlpha();          // waking from a death scene: the world fades in out of black
		if (wake > 0.0F) this.drawRect(0, 0, sw, sh, ((int) (wake * 255) << 24));
		float fa = SphereDread.flashAlpha();
		if (fa > 0.0F) {                                                 // the moment the eyes open: white, then red
			this.drawRect(0, 0, sw, sh, ((int) (fa * fa * 185) << 24) | 0xF4ECE4);
			this.drawRect(0, 0, sw, sh, ((int) (fa * 110) << 24) | 0x8E0E0E);
		}
		MobSphere boss = SphereDread.boss();
		btavillagers$music(boss);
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

	/** Held by the bungee acolyte, in first person: his arms round you, under the hotbar (see BungeeGrip). */
	@Inject(method = "renderGameOverlay(FZII)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/hud/component/HudComponents;getComponents()Ljava/util/List;"))
	private void btavillagers$bungeeGrip(float partialTick, boolean flag, int a, int b, CallbackInfo ci) {
		if (this.mc == null || this.mc.resolution == null) return;
		villagers.BungeeGrip.render(this, this.mc, this.mc.resolution.getScaledWidthScreenCoords(), this.mc.resolution.getScaledHeightScreenCoords());
	}

	/** The cutscene's frame: black bars, the white of the word, the word itself, and the line typed under it. */
	@Inject(method = "renderGameOverlay(FZII)V", at = @At("TAIL"))
	private void btavillagers$cutscene(float partialTick, boolean flag, int a, int b, CallbackInfo ci) {
		if (!SphereCutscene.active() || this.mc == null || this.mc.resolution == null || this.fontRenderer == null) return;
		int sw = this.mc.resolution.getScaledWidthScreenCoords();
		int sh = this.mc.resolution.getScaledHeightScreenCoords();
		float st = SphereCutscene.strike();
		if (st > 0.0F) this.drawRect(0, 0, sw, sh, ((int) (st * st * 200) << 24) | 0xFFF4EC);
		float kn = SphereCutscene.kneel();
		if (kn > 0.0F) {                                                 // the dark closing in from the sides as you go down
			int va = (int) (kn * 150);
			this.drawGradientRect(0, sh / 2, sw, sh, 0x00000000, (va << 24));
			this.drawGradientRect(0, 0, sw, sh / 3, ((va / 2) << 24), 0x00000000);
		}
		int bar = (int) (sh * 0.13F * SphereCutscene.bars());
		if (bar > 0) {
			this.drawRect(0, 0, sw, bar, 0xFF000000);
			this.drawRect(0, sh - bar, sw, sh, 0xFF000000);
		}
		float wa = SphereCutscene.wordAlpha();
		if (wa > 0.03F) {
			float grow = 5.0F + 1.2F * (1.0F - wa) + st * 1.5F;         // slams in large, drifts larger as it fades
			GLRenderer.pushFrame();
			GLRenderer.modelM4f().translate(sw / 2.0F, sh * 0.40F, 0.0F).scale(grow, grow, 1.0F);
			this.drawStringCenteredShadow(this.fontRenderer, SphereCutscene.WORD, 0, -4, (Math.max(8, (int) (wa * 255)) << 24) | 0xE01818);
			GLRenderer.popFrame();
		}
		int chars = SphereCutscene.lineChars();
		float la = SphereCutscene.lineAlpha();
		if (chars > 0 && la > 0.03F) {
			String line = SphereCutscene.LINE;
			int full = this.fontRenderer.stringWidth(line);
			GLRenderer.pushFrame();
			GLRenderer.modelM4f().translate(sw / 2.0F, sh - bar - 30.0F, 0.0F).scale(1.5F, 1.5F, 1.0F);
			this.drawStringShadow(this.fontRenderer, line.substring(0, chars), -full / 2, 0, (Math.max(8, (int) (la * 255)) << 24) | 0xE8D8D0);
			GLRenderer.popFrame();
		}
	}
}
