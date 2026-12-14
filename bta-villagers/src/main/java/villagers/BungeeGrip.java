package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.render.renderer.BlendFactor;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.client.render.renderer.State;
import net.minecraft.core.util.helper.MathHelper;

/**
 * Held by the bungee acolyte, seen from your own eyes. Your view would be inside him - he hangs upside down with his
 * head at your chest - so in first person he isn't drawn at all (MobRendererBungee), and instead his arms are, over
 * the view: two red sleeves coming up from the bottom corners and locked across your chest from behind, grey hands
 * clasped. They come up when he takes hold, sway with the rope, jolt with each pull of the haul, and when he lets go
 * at the top they fall open and away. Drawn under the hotbar and the rest of the HUD (HudIngameMixin).
 */
@Environment(EnvType.CLIENT)
public final class BungeeGrip {
	private static final String TEX = "/assets/btavillagers/textures/gui/bungee_grip.png";
	private static float hold;
	private static long last;

	private BungeeGrip() {}

	/** You, in first person, in this one's arms: then he's not drawn, his grip is. */
	public static boolean viewerHeldBy(MobBungee b) {
		Minecraft mc = Minecraft.getMinecraft();
		return mc != null && mc.thePlayer != null && mc.thePlayer.vehicle == b && mc.activeCamera != null && !mc.activeCamera.showPlayer();
	}

	public static void render(Gui gui, Minecraft mc, int sw, int sh) {
		long now = System.nanoTime();
		float dt = last == 0L ? 0.0F : Math.min(0.1F, (now - last) / 1.0E9F);
		last = now;
		MobBungee b = mc.thePlayer != null && mc.thePlayer.vehicle instanceof MobBungee ? (MobBungee) mc.thePlayer.vehicle : null;
		boolean held = b != null && mc.activeCamera != null && !mc.activeCamera.showPlayer();
		hold = held ? Math.min(1.0F, hold + dt * 5.0F) : Math.max(0.0F, hold - dt * 3.5F);
		if (hold <= 0.0F) return;
		float t = now / 1.0E9F;
		float away = (1.0F - hold) * (1.0F - hold);                       // coming up into view, or falling away
		float sway = MathHelper.sin(t * 1.7F) * 0.035F;
		float bob = MathHelper.sin(t * 2.3F) * 0.012F * sh;
		float jolt = b != null && b.state() == MobBungee.RISE ? 0.02F * sh * Math.max(0.0F, MathHelper.sin(t * 6.2831855F / 0.34F)) : 0.0F;
		float s = sw / 30.0F, dy = away * 0.5F * sh + bob + jolt, dx = away * 0.3F * sw;
		mc.textureManager.loadTexture(TEX).bind();
		GLRenderer.enableState(State.BLEND);
		GLRenderer.setBlendFunc(BlendFactor.SRC_ALPHA, BlendFactor.ONE_MINUS_SRC_ALPHA);
		GLRenderer.setColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		arm(gui, 1.125F * sw + dx, 1.02F * sh + dy, 0.43F * sw + dx, 0.72F * sh + dy, s, false, -sway);   // his right, under
		arm(gui, -0.125F * sw - dx, 1.02F * sh + dy, 0.57F * sw - dx, 0.70F * sh + dy, s, true, sway);   // his left, over it
	}

	/**
	 * One arm, from its shoulder off the edge of the screen (bx, by) to his hand (tx, ty), at s px a texel: the hand
	 * and cuff at the end, and as much sleeve behind it as it takes to reach the shoulder, a texel a texel - never
	 * stretched.
	 */
	private static void arm(Gui gui, float bx, float by, float tx, float ty, float s, boolean mirror, float sway) {
		float dx = tx - bx, dy = ty - by, len = MathHelper.sqrt(dx * dx + dy * dy);
		float ang = (float) Math.atan2(dy, dx) - (float) Math.PI / 2.0F + sway;
		GLRenderer.pushFrame();
		GLRenderer.modelM4f().translate(tx, ty, 0.0F).rotateZ(ang).scale(mirror ? -s : s, s, 1.0F);
		gui.drawTexturedModalRect(-3, -5, 0, 9, 6, 5, 1.0 / 16.0, 1.0 / 16.0);           // cuff and hand
		int n = (int) Math.ceil((len / s - 5.0F) / 9.0F);
		for (int k = 0; k < n; k++) gui.drawTexturedModalRect(-3, -14 - 9 * k, 0, 0, 6, 9, 1.0 / 16.0, 1.0 / 16.0);   // sleeve
		GLRenderer.popFrame();
	}
}
