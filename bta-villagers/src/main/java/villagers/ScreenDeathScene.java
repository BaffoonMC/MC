package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.Screen;
import net.minecraft.client.gui.ScreenGameOver;
import net.minecraft.client.render.EntityRendererDispatcher;
import net.minecraft.client.render.entity.MobRendererPlayer;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.sound.SoundCategory;

/**
 * Plays a death scene (DeathScenes): each still fades up out of black, its caption types itself out underneath,
 * then it fades away and the next one comes. Where you are on display, your own face - off your skin - is drawn
 * into the gap left for it, darkened to the picture, and the blood is painted over it. After the last one, a moment
 * of black, then the ordinary death screen. Click (or space) to move on; Esc skips to the death screen.
 */
@Environment(EnvType.CLIENT)
public class ScreenDeathScene extends Screen {
	private static final int PW = 640, PH = 400;                 // a still, inside its 1024x512 texture
	private static final float FADE_IN = 1.1F, FADE_OUT = 0.6F, TYPE_START = 0.8F, CHARS_PER_S = 28.0F;
	private final int scene;
	private int panel = -1;
	private long panelStart, endStart;
	private boolean ending;
	/** While a scene plays, every other sound is held back (SoundEngineDeathSceneMixin). */
	public static volatile boolean playing;
	// the sound of it: a drone under everything, a heartbeat slowing until it stops, a quill writing the captions,
	// and each scene's own sounds, cued against its pictures (tools/death_scene_sound.py)
	private long sceneStart;
	private float nextBeat = 0.4F, beatGap = 0.5F;
	private int quillAt, cueDone;
	private static final String DRONE = "btav_death_drone", FLIES = "btav_death_flies", CHOIR = "btav_death_choir";
	/** {scene, picture, seconds in, sound, volume, pitch, id or null} */
	private static final Object[][] CUES = {
		{0, 0, 0.4F, "btavillagers:bearer_step", 0.8F, 0.9F, null}, {0, 0, 1.6F, "btavillagers:bearer_step", 0.85F, 0.88F, null},
		{0, 0, 2.8F, "btavillagers:bearer_step", 0.9F, 0.86F, null}, {0, 0, 4.0F, "btavillagers:bearer_step", 0.95F, 0.85F, null},
		{0, 2, 0.2F, "btavillagers:death_flies", 0.5F, 1.0F, FLIES},
		{1, 0, 0.6F, "btavillagers:death_creak", 0.6F, 1.0F, null},
		{1, 1, 0.8F, "btavillagers:body_thud", 0.9F, 0.7F, null},
		{1, 2, 0.3F, "btavillagers:death_creak", 0.5F, 0.9F, null}, {1, 2, 0.5F, "btavillagers:death_flies", 0.45F, 1.0F, FLIES},
		{2, 0, 1.0F, "btavillagers:cultist_idle", 0.4F, 0.75F, null}, {2, 0, 2.6F, "btavillagers:cultist_idle", 0.35F, 0.7F, null},
		{2, 1, 0.3F, "btavillagers:death_drag", 0.7F, 1.0F, null},
		{2, 2, 0.3F, "btavillagers:death_flies", 0.5F, 1.0F, FLIES},
		{3, 1, 0.3F, "btavillagers:death_blade", 0.7F, 1.0F, null},
		{3, 2, 0.3F, "btavillagers:death_flies", 0.5F, 1.0F, FLIES},
		{4, 0, 0.3F, "btavillagers:death_choir", 0.7F, 1.0F, CHOIR},
		{4, 2, 0.3F, "btavillagers:death_flies", 0.5F, 1.0F, FLIES},
	};

	public ScreenDeathScene(int scene) {
		super();
		this.scene = scene;
	}

	@Override public boolean isPauseScreen() { return false; }

	@Override
	public void init() {
		super.init();
		if (panel < 0) {
			playing = true;
			hushWorld();
			mc.sndManager.playSound("btavillagers:village_sting", SoundCategory.GUI_SOUNDS, 1.0F, 0.8F);
			mc.sndManager.playSoundWithID("btavillagers:death_drone", SoundCategory.GUI_SOUNDS, 0.55F, 1.0F, DRONE);
			sceneStart = System.nanoTime();
			next();
		}
	}

	private int panels() { return DeathScenes.CAPTIONS[scene].length; }

	private float duration(int p) { return 4.2F + DeathScenes.CAPTIONS[scene][p].length() * 0.04F; }

	private void next() {
		panelStart = System.nanoTime();
		if (panel + 1 >= panels()) { ending = true; endStart = panelStart; silence(); return; }   // and then nothing
		panel++;
		quillAt = 0; cueDone = 0;
		if (panel > 0) mc.sndManager.playSound("btavillagers:body_thud", SoundCategory.GUI_SOUNDS, 0.7F, 0.55F);
	}

	@Override
	public void removed() {
		super.removed();
		playing = false;
	}

	/** Cuts off what the world is already playing - the music, and every short sound still sounding - and keeps it quiet. */
	private void hushWorld() {
		mc.sndManager.stopMusic();
		mc.sndManager.ticksBeforeMusic = Math.max(mc.sndManager.ticksBeforeMusic, 2400);
		mc.sndManager.ticksBeforeAmbience = Math.max(mc.sndManager.ticksBeforeAmbience, 2400);
		try {
			Object ss = net.minecraft.client.sound.SoundEngine.class.getMethod("getSoundSystem").invoke(null);
			if (ss == null) return;
			try { ss.getClass().getMethod("removeTemporarySources").invoke(ss); } catch (Throwable ignored) {}
			java.lang.reflect.Method stop = ss.getClass().getMethod("stop", String.class);
			for (String id : new String[]{net.minecraft.client.sound.SoundEngine.BG_MUSIC, net.minecraft.client.sound.SoundEngine.STREAMING}) {
				try { stop.invoke(ss, id); } catch (Throwable ignored) {}
			}
		} catch (Throwable ignored) {}
	}

	private void finish() {
		playing = false;
		silence();
		mc.displayScreen(new ScreenGameOver());
	}

	/** Cuts the long sounds off (the sound system lives in a library loaded at runtime, so it is reached by name). */
	private void silence() {
		try {
			Object ss = net.minecraft.client.sound.SoundEngine.class.getMethod("getSoundSystem").invoke(null);
			if (ss == null) return;
			java.lang.reflect.Method stop = ss.getClass().getMethod("stop", String.class);
			for (String id : new String[]{DRONE, FLIES, CHOIR}) stop.invoke(ss, id);
		} catch (Throwable ignored) {}
	}

	private void play(String sound, float vol, float pitch, String id) {
		if (id != null) mc.sndManager.playSoundWithID(sound, SoundCategory.GUI_SOUNDS, vol, pitch, id);
		else mc.sndManager.playSound(sound, SoundCategory.GUI_SOUNDS, vol, pitch);
	}

	/** This frame's sounds: the heartbeat (slower each beat, stopping when the last picture comes), the quill, the cues. */
	private void sounds(float t, int typed) {
		float st = (System.nanoTime() - sceneStart) / 1.0E9F;
		if (panel < panels() - 1 && st >= nextBeat) {
			play("btavillagers:death_beat", 0.7F, 1.0F, null);
			beatGap *= 1.045F;
			nextBeat = st + beatGap;
		}
		while (typed >= quillAt + 5) {
			quillAt += 5;
			play("btavillagers:death_quill", 0.18F, 0.9F + (float) Math.random() * 0.2F, null);
		}
		int k = 0;
		for (Object[] c : CUES) {
			if ((Integer) c[0] != scene || (Integer) c[1] != panel) continue;
			if ((cueDone & (1 << k)) == 0 && t >= (Float) c[2]) {
				cueDone |= 1 << k;
				play((String) c[3], (Float) c[4], (Float) c[5], (String) c[6]);
			}
			k++;
		}
	}

	private static float clamp01(float v) { return v < 0 ? 0 : v > 1 ? 1 : v; }

	@Override
	public void render(int mx, int my, float partialTick) {
		drawRect(0, 0, width, height, 0xFF000000);
		long now = System.nanoTime();
		if (ending) {                                                      // a moment of black, then the death screen
			if ((now - endStart) / 1.0E9F > 1.4F) finish();
			return;
		}
		float t = (now - panelStart) / 1.0E9F, dur = duration(panel);
		if (t > dur) { next(); return; }
		int pw = Math.min(width - 20, (int) ((height - 46) * 1.6F)), ph = pw * PH / PW;
		int px = (width - pw) / 2, py = Math.max(6, (height - ph - 30) / 2);
		float k = pw / (float) PW;
		GLRenderer.setColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		GLRenderer.pushFrame();
		GLRenderer.modelM4f().translate(px, py, 0.0F).scale(k, k, 1.0F);
		mc.textureManager.loadTexture("/assets/btavillagers/textures/gui/death/" + DeathScenes.SCENES[scene] + "_" + (panel + 1) + ".png").bind();
		drawTexturedModalRect(0, 0, 0, 0, PW, PH, 1.0 / 1024.0, 1.0 / 512.0);
		int[] face = DeathScenes.FACES[scene][panel];
		if (face != null) drawFace(face);
		GLRenderer.popFrame();
		// fading up out of black, and away again
		float vis = Math.min(clamp01(t / FADE_IN), clamp01((dur - t) / FADE_OUT));
		int a = (int) ((1.0F - vis) * 255.0F);
		if (a > 0) drawRect(px, py, px + pw, py + ph, a << 24);
		// the caption, typed out
		String cap = DeathScenes.CAPTIONS[scene][panel];
		int n = Math.max(0, Math.min(cap.length(), (int) ((t - TYPE_START) * CHARS_PER_S)));
		sounds(t, n);
		if (n > 0) {
			int ca = Math.max(16, (int) (clamp01((dur - t) / FADE_OUT) * 255.0F));
			drawStringCenteredShadow(fontRenderer, cap.substring(0, n), width / 2, py + ph + 12, (ca << 24) | 0xD6C6AA);
		}
	}

	/** Your face off your skin, into the gap, darkened to the picture; then the blood painted over it. */
	private void drawFace(int[] f) {
		Player p = mc.thePlayer;
		boolean bound = false;
		try {
			if (p != null) {
				Object r = EntityRendererDispatcher.instance.getRenderer(p);
				if (r instanceof MobRendererPlayer) { ((MobRendererPlayer) r).loadEntityTexture(p); bound = true; }
			}
		} catch (Throwable ignored) {}
		if (bound) {
			GLRenderer.pushFrame();
			GLRenderer.modelM4f().translate(f[0], f[1], 0.0F).scale(f[2] / 8.0F, f[3] / 8.0F, 1.0F);
			GLRenderer.setColor4f(0.82F, 0.56F, 0.5F, 1.0F);
			drawTexturedModalRect(0, 0, 8, 8, 8, 8, 1.0 / 64.0, 1.0 / 64.0);      // the face
			drawTexturedModalRect(0, 0, 40, 8, 8, 8, 1.0 / 64.0, 1.0 / 64.0);     // and whatever is worn over it
			GLRenderer.setColor4f(1.0F, 1.0F, 1.0F, 1.0F);
			GLRenderer.popFrame();
		}
		mc.textureManager.loadTexture("/assets/btavillagers/textures/gui/death/" + DeathScenes.SCENES[scene] + "_" + (panel + 1) + "_face.png").bind();
		drawTexturedModalRect(0, 0, 0, 0, PW, PH, 1.0 / 1024.0, 1.0 / 512.0);
	}

	@Override
	public void mouseClicked(int mx, int my, int button) {
		if (!ending) next();
	}

	@Override
	public void keyPressed(char c, int key, int mx, int my) {
		if (key == 1) { finish(); return; }                                    // Esc: straight to the death screen
		if (c == ' ' || key == 28) { if (!ending) next(); }
	}
}
