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
 * into the gap left for it, darkened to the picture, and the blood is painted over it. After the last one the picture
 * dims where it is, "You were taken." comes up over it, and then the way back: wake up (respawn - the world fades in
 * out of black) or the title screen. Click (or space) to move on; Esc skips to the end.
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
	/** Set around the scene's own sounds, which are let through while everything else is held back. */
	public static volatile boolean ownSound;
	/** When you woke up (respawned) from a scene, for the world fading in out of black (HudIngameMixin). */
	private static volatile long wokeAt;
	private boolean buttonsShown;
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
		{0, 2, 0.2F, "btavillagers:death_flies", 0.6F, 1.0F, FLIES},
		{1, 0, 0.6F, "btavillagers:death_creak", 0.5F, 1.0F, null},
		{1, 1, 0.8F, "btavillagers:body_thud", 0.9F, 0.7F, null},
		{1, 2, 0.3F, "btavillagers:death_creak", 0.42F, 0.9F, null}, {1, 2, 0.5F, "btavillagers:death_flies", 0.6F, 1.0F, FLIES},
		{2, 0, 1.0F, "btavillagers:cultist_idle", 0.4F, 0.75F, null}, {2, 0, 2.6F, "btavillagers:cultist_idle", 0.35F, 0.7F, null},
		{2, 1, 0.4F, "btavillagers:rider_cheer", 0.9F, 1.15F, null}, {2, 1, 1.2F, "btavillagers:rider_cheer", 0.85F, 0.92F, null},   // round you, laughing
		{2, 1, 1.9F, "btavillagers:cultist_idle", 0.6F, 1.2F, null}, {2, 1, 2.3F, "btavillagers:rider_cheer", 0.9F, 1.3F, null},
		{2, 1, 3.1F, "btavillagers:rider_cheer", 0.8F, 1.05F, null}, {2, 1, 4.0F, "btavillagers:rider_cheer", 0.7F, 0.85F, null},
		{2, 2, 0.3F, "btavillagers:death_drag", 0.55F, 1.0F, null},
		{2, 3, 0.3F, "btavillagers:death_flies", 0.6F, 1.0F, FLIES},
		{3, 1, 0.3F, "btavillagers:death_blade", 0.55F, 1.0F, null},
		{3, 2, 0.3F, "btavillagers:death_flies", 0.6F, 1.0F, FLIES},
		{4, 0, 0.3F, "btavillagers:death_choir", 0.7F, 1.0F, CHOIR},
		{4, 2, 0.3F, "btavillagers:death_flies", 0.6F, 1.0F, FLIES},
		// speared: it charges, the spear goes in, they cheer you home, the wind at the edge of the village
		{5, 0, 0.4F, "btavillagers:bearer_step", 0.85F, 0.95F, null}, {5, 0, 1.1F, "btavillagers:bearer_step", 0.9F, 0.93F, null},
		{5, 0, 1.8F, "btavillagers:bearer_step", 0.95F, 0.92F, null}, {5, 0, 2.5F, "btavillagers:bearer_step", 1.0F, 0.9F, null},
		{5, 0, 3.2F, "btavillagers:rider_cheer", 0.7F, 1.1F, null},
		{5, 1, 0.3F, "btavillagers:death_blade", 0.6F, 0.8F, null}, {5, 1, 0.5F, "btavillagers:body_thud", 0.9F, 0.6F, null},
		{5, 2, 0.6F, "btavillagers:rider_cheer", 0.8F, 1.0F, null}, {5, 2, 1.6F, "btavillagers:cultist_idle", 0.5F, 0.9F, null},
		{5, 2, 2.4F, "btavillagers:bearer_step", 0.6F, 0.85F, null}, {5, 2, 3.6F, "btavillagers:bearer_step", 0.5F, 0.85F, null},
		{5, 3, 0.3F, "btavillagers:death_creak", 0.4F, 0.8F, null}, {5, 3, 0.6F, "btavillagers:death_flies", 0.6F, 1.0F, FLIES},
		// dragged: the rope pulls tight, the long drag, hung up, swaying as it walks
		{6, 0, 0.3F, "btavillagers:death_creak", 0.6F, 1.2F, null}, {6, 0, 0.8F, "btavillagers:death_drag", 0.6F, 1.0F, null},
		{6, 1, 0.2F, "btavillagers:death_drag", 0.6F, 0.9F, null}, {6, 1, 0.6F, "btavillagers:bearer_step", 0.7F, 0.85F, null},
		{6, 1, 1.8F, "btavillagers:bearer_step", 0.7F, 0.85F, null}, {6, 1, 2.4F, "btavillagers:death_drag", 0.55F, 0.85F, null},
		{6, 1, 3.0F, "btavillagers:bearer_step", 0.7F, 0.85F, null},
		{6, 2, 0.3F, "btavillagers:body_thud", 0.7F, 0.8F, null}, {6, 2, 0.4F, "btavillagers:death_creak", 0.55F, 0.9F, null},
		{6, 3, 0.5F, "btavillagers:bearer_step", 0.55F, 0.85F, null}, {6, 3, 1.0F, "btavillagers:death_creak", 0.4F, 0.85F, null},
		{6, 3, 1.9F, "btavillagers:bearer_step", 0.55F, 0.85F, null}, {6, 3, 2.4F, "btavillagers:death_creak", 0.4F, 0.8F, null},
		{6, 3, 3.3F, "btavillagers:bearer_step", 0.55F, 0.85F, null}, {6, 3, 0.6F, "btavillagers:death_flies", 0.6F, 1.0F, FLIES},
	};

	private final int head, trophy;

	public ScreenDeathScene(int scene) {
		super();
		this.scene = scene;
		this.head = DeathScenes.head();
		this.trophy = DeathScenes.trophy();
	}

	@Override public boolean isPauseScreen() { return false; }

	@Override
	public void init() {
		super.init();
		buttons.clear();
		if (buttonsShown) addButtons();
		if (panel < 0) {
			playing = true;
			hushWorld();
			play("btavillagers:village_sting", 0.85F, 0.8F, null);
			play("btavillagers:death_drone", 0.75F, 1.0F, DRONE);
			sceneStart = System.nanoTime();
			next();
		}
	}

	private int panels() { return DeathScenes.CAPTIONS[scene].length; }

	private float duration(int p) { return 4.2F + DeathScenes.CAPTIONS[scene][p].length() * 0.04F; }

	private void next() {
		panelStart = System.nanoTime();
		if (panel + 1 >= panels()) { toEnd(); return; }
		panel++;
		quillAt = 0; cueDone = 0;
		if (panel > 0) play("btavillagers:body_thud", 0.9F, 0.55F, null);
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

	/**
	 * The scene's own sounds, let through the hush by ownSound. They are played right where you are, as world sounds:
	 * the engine plays sounds that have no place at a quarter of their volume, so these would be lost under the game.
	 */
	private void play(String sound, float vol, float pitch, String id) {
		ownSound = true;
		try {
			Player p = mc.thePlayer;
			if (p == null) {
				if (id != null) mc.sndManager.playSoundWithID(sound, SoundCategory.WORLD_SOUNDS, vol, pitch, id);
				else mc.sndManager.playSound(sound, SoundCategory.WORLD_SOUNDS, vol, pitch);
			} else if (id != null) mc.sndManager.playSoundWithIdAtPos(sound, SoundCategory.WORLD_SOUNDS, (float) p.x, (float) p.y, (float) p.z, vol, pitch, id);
			else mc.sndManager.playSoundAt(sound, SoundCategory.WORLD_SOUNDS, (float) p.x, (float) p.y, (float) p.z, vol, pitch);
		} finally { ownSound = false; }
	}

	/** The last picture is over (or skipped to): it stays, dimming, and the way back comes up over it. */
	private void toEnd() {
		if (ending) return;
		ending = true;
		endStart = System.nanoTime();
	}

	private void addButtons() {
		boolean hardcore = mc.thePlayer != null && mc.thePlayer.getGamemode() == net.minecraft.core.player.gamemode.Gamemodes.HARDCORE;
		net.minecraft.core.lang.I18n i18n = net.minecraft.core.lang.I18n.getInstance();
		buttons.add(new net.minecraft.client.gui.ButtonElement(1, width / 2 - 100, height - 64,
			hardcore ? i18n.translateKey("gui.game_over.button.respawn.spectator") : "Wake up"));
		buttons.add(new net.minecraft.client.gui.ButtonElement(2, width / 2 - 100, height - 40, i18n.translateKey("gui.game_over.button.title_screen")));
	}

	@Override
	protected void buttonClicked(net.minecraft.client.gui.ButtonElement b) {
		if (b.id == 1) {                                                     // wake up: back into the world, out of black
			playing = false;
			silence();
			if (mc.thePlayer != null) mc.thePlayer.respawnPlayer();
			mc.displayScreen(null);
			wokeAt = System.nanoTime();
			play("btavillagers:death_beat", 1.0F, 1.0F, null);                // your heart, going again
		} else if (b.id == 2) {                                              // as the death screen does it
			playing = false;
			silence();
			if (mc.isMultiplayerWorld()) mc.currentWorld.sendQuittingDisconnectingPacket();
			mc.changeWorld(null);
			mc.displayScreen(new net.minecraft.client.gui.ScreenMainMenu());
		}
	}

	/** How dark the world still is after waking from a scene: black for a moment, then fading out over a few seconds. */
	public static float wakeAlpha() {
		long w = wokeAt;
		if (w == 0L) return 0.0F;
		float s = (System.nanoTime() - w) / 1.0E9F;
		if (s > 3.2F) { wokeAt = 0L; return 0.0F; }
		if (s < 0.5F) return 1.0F;
		float u = (s - 0.5F) / 2.7F;
		return 1.0F - u * u * (3.0F - 2.0F * u);
	}

	/** Turns a long sound down, by name, without stopping it. */
	private static void volumeOf(String id, float v) {
		try {
			Object ss = net.minecraft.client.sound.SoundEngine.class.getMethod("getSoundSystem").invoke(null);
			if (ss != null) ss.getClass().getMethod("setVolume", String.class, float.class).invoke(ss, id, v);
		} catch (Throwable ignored) {}
	}

	/** This frame's sounds: the heartbeat (slower each beat, stopping when the last picture comes), the quill, the cues. */
	private void sounds(float t, int typed) {
		float st = (System.nanoTime() - sceneStart) / 1.0E9F;
		if (panel < panels() - 1 && st >= nextBeat) {
			play("btavillagers:death_beat", 1.0F, 1.0F, null);
			beatGap *= 1.045F;
			nextBeat = st + beatGap;
		}
		while (typed >= quillAt + 5) {
			quillAt += 5;
			play("btavillagers:death_quill", 0.3F, 0.9F + (float) Math.random() * 0.2F, null);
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
		float t = (now - panelStart) / 1.0E9F, dur = duration(panel);
		float te = ending ? (now - endStart) / 1.0E9F : 0.0F;
		if (!ending && t > dur) { next(); if (!ending) return; te = 0.0F; }
		int pw = Math.min(width - 20, (int) ((height - 46) * 1.6F)), ph = pw * PH / PW;
		int px = (width - pw) / 2, py = Math.max(6, (height - ph - 30) / 2);
		float k = pw / (float) PW;
		GLRenderer.setColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		GLRenderer.pushFrame();
		GLRenderer.modelM4f().translate(px, py, 0.0F).scale(k, k, 1.0F);
		String still = DeathScenes.still(scene, panel, head, trophy);
		mc.textureManager.loadTexture("/assets/btavillagers/textures/gui/death/" + still + ".png").bind();
		drawTexturedModalRect(0, 0, 0, 0, PW, PH, 1.0 / 1024.0, 1.0 / 512.0);
		drawYou(still);
		GLRenderer.popFrame();
		drawRect(0, 0, width, py, 0xFF000000);                               // whatever of you falls outside the frame stays out of sight
		drawRect(0, py + ph, width, height, 0xFF000000);
		drawRect(0, py, px, py + ph, 0xFF000000);
		drawRect(px + pw, py, width, py + ph, 0xFF000000);
		// fading up out of black, and away again - or, at the end, dimming where it is
		float vis = ending ? 1.0F - 0.72F * ease(clamp01(te / 2.2F)) : Math.min(clamp01(t / FADE_IN), panel == panels() - 1 ? 1.0F : clamp01((dur - t) / FADE_OUT));
		if (ending && panel < panels() - 1) vis = Math.min(vis, clamp01(1.0F - te / 0.6F) * 0.6F + 0.28F);
		int a = (int) ((1.0F - vis) * 255.0F);
		if (a > 0) drawRect(px, py, px + pw, py + ph, a << 24);
		if (ending) {
			String last = DeathScenes.CAPTIONS[scene][panel];                    // the last line lingers a moment, fading
			int la = (int) (clamp01(1.0F - te / 1.4F) * 255.0F);
			if (la > 8) drawStringCenteredShadow(fontRenderer, last, width / 2, py + ph + 12, (la << 24) | 0xD6C6AA);
			endScreen(te, py, ph);
			super.render(mx, my, partialTick);                                     // the buttons
			return;
		}
		// the caption, typed out
		String cap = DeathScenes.CAPTIONS[scene][panel];
		int n = Math.max(0, Math.min(cap.length(), (int) ((t - TYPE_START) * CHARS_PER_S)));
		sounds(t, n);
		if (n > 0) {
			int ca = panel == panels() - 1 ? 255 : Math.max(16, (int) (clamp01((dur - t) / FADE_OUT) * 255.0F));
			drawStringCenteredShadow(fontRenderer, cap.substring(0, n), width / 2, py + ph + 12, (ca << 24) | 0xD6C6AA);
		}
	}

	private static float ease(float u) { return u * u * (3.0F - 2.0F * u); }

	/** Over the dimmed last picture: "You were taken.", a line under it, then the buttons. */
	private void endScreen(float te, int py, int ph) {
		volumeOf(DRONE, 0.75F * Math.max(0.3F, 1.0F - te / 4.0F));
		float ta = clamp01((te - 0.9F) / 1.4F);
		if (ta > 0.02F) {
			GLRenderer.pushFrame();
			GLRenderer.modelM4f().translate(width / 2.0F, py + ph * 0.36F, 0.0F).scale(2.6F, 2.6F, 1.0F);
			drawStringCenteredShadow(fontRenderer, "You were taken.", 0, -4, (Math.max(8, (int) (ta * 255)) << 24) | 0xB01A1A);
			GLRenderer.popFrame();
		}
		float la = clamp01((te - 2.0F) / 1.2F);
		if (la > 0.02F) drawStringCenteredShadow(fontRenderer, "They will want you again.", width / 2, (int) (py + ph * 0.36F) + 22, (Math.max(8, (int) (la * 200)) << 24) | 0xC8B8A0);
		if (!buttonsShown && te > 2.8F) { buttonsShown = true; addButtons(); }
	}

	private static final java.util.Map<String, float[][]> QUADS = new java.util.HashMap<>();

	/** A still's faces of you: row 0 the tint, then per face {layer, shade, u0, v0, x0, y0, ... u3, v3, x3, y3}; null if you aren't in it. */
	private static float[][] quads(String key) {
		if (QUADS.containsKey(key)) return QUADS.get(key);
		float[][] out = null;
		try (java.io.InputStream in = ScreenDeathScene.class.getResourceAsStream("/assets/btavillagers/textures/gui/death/" + key + ".quads")) {
			if (in != null) {
				java.util.List<float[]> rows = new java.util.ArrayList<>();
				java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
				for (String line; (line = r.readLine()) != null; ) {
					line = line.trim();
					if (line.isEmpty()) continue;
					String[] p = line.split("\\s+");
					int from = p[0].equals("tint") ? 1 : 0;
					float[] row = new float[p.length - from];
					for (int i = from; i < p.length; i++) row[i - from] = Float.parseFloat(p[i]);
					rows.add(row);
				}
				out = rows.toArray(new float[0][]);
			}
		} catch (Exception ignored) {}
		QUADS.put(key, out);
		return out;
	}

	/** You, off your own skin, every face the picture shows, lit and darkened to it; then the picture with you cut out goes back over. */
	private void drawYou(String key) {
		float[][] q = quads(key);
		if (q == null) return;
		Player p = mc.thePlayer;
		boolean bound = false;
		try {
			if (p != null) {
				Object r = EntityRendererDispatcher.instance.getRenderer(p);
				if (r instanceof MobRendererPlayer) { ((MobRendererPlayer) r).loadEntityTexture(p); bound = true; }
			}
		} catch (Throwable ignored) {}
		if (bound) {                                                          // (if not, the still's own stand-in shows through)
			net.minecraft.client.render.tessellator.TessellatorGeneral t = GLRenderer.getTessellator();
			float[] tint = q[0];
			for (int i = 1; i < q.length; i++) {
				float[] f = q[i];
				float sh = f[1];
				GLRenderer.setColor4f(tint[0] * sh, tint[1] * sh, tint[2] * sh, 1.0F);
				t.startDrawingQuads();
				for (int c = 0; c < 4; c++) t.addVertexWithUV(f[4 + c * 4], f[5 + c * 4], 0.0, f[2 + c * 4] / 64.0, f[3 + c * 4] / 64.0);
				t.draw();
			}
			GLRenderer.setColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		}
		mc.textureManager.loadTexture("/assets/btavillagers/textures/gui/death/" + key + "_over.png").bind();
		drawTexturedModalRect(0, 0, 0, 0, PW, PH, 1.0 / 1024.0, 1.0 / 512.0);
	}

	@Override
	public void mouseClicked(int mx, int my, int button) {
		if (ending) { super.mouseClicked(mx, my, button); return; }          // the buttons
		next();
	}

	@Override
	public void keyPressed(char c, int key, int mx, int my) {
		if (key == 1) { toEnd(); return; }                                     // Esc: straight to the end (it won't close)
		if (!ending && (c == ' ' || key == 28)) next();
	}
}
