package villagers;

import net.minecraft.core.entity.player.Player;

/**
 * "FALL." - the moment the Sphere wakes and notices you. Eleven seconds in which the game is taken out
 * of the player's hands: the view is dragged to the god's face and pushed in close, the word lands,
 * the player drops to their knees, and it tells them they are alone.
 *
 * This class is only a clock and some curves (no client classes), so the boss can ask it whether to
 * hold still. The client mixins read it: the camera (zoom, height), the input lock, the HUD (bars and
 * words) and the player model (the kneel).
 */
public final class SphereCutscene {
	private SphereCutscene() {}

	public static final float LENGTH = 11.0F;
	/** When the voice clip starts, and where its two parts fall inside it (see tools/sphere_fall_voice.py). */
	static final float VOICE_AT = 2.6F, WORD_AT = VOICE_AT + 0.9F, LINE_AT = VOICE_AT + 3.45F, LINE_LEN = 2.7F;
	public static final String WORD = "FALL.", LINE = "You are alone, child.";

	private static long startNano = -1;
	private static MobSphere boss;
	private static float yaw0, pitch0;
	private static boolean voiced, struck;

	/** Called by the Sphere on the client the instant its eyes open. */
	public static void begin(MobSphere sphere) {
		if (active()) return;
		boss = sphere;
		startNano = System.nanoTime();
		yaw0 = Float.NaN;
		voiced = struck = false;
	}

	/** Seconds since it began, or -1 when nothing is playing. */
	public static float time() {
		if (startNano < 0) return -1.0F;
		float t = (System.nanoTime() - startNano) / 1.0E9F;
		if (t >= LENGTH || boss == null || boss.isRemoved()) { startNano = -1; boss = null; return -1.0F; }
		return t;
	}

	public static boolean active() { return time() >= 0.0F; }

	private static float ramp(float t, float a, float b) {
		float x = (t - a) / (b - a);
		x = x < 0 ? 0 : x > 1 ? 1 : x;
		return x * x * (3 - 2 * x);
	}

	/** Movement, jumping and clicks are refused for almost the whole of it. */
	public static boolean locked() { float t = time(); return t >= 0.0F && t < LENGTH - 0.8F; }

	/** Black bars, 0..1. */
	public static float bars() { float t = time(); return t < 0 ? 0 : ramp(t, 0.0F, 0.5F) * (1 - ramp(t, LENGTH - 1.2F, LENGTH)); }

	/** What the field of view is multiplied by: 1 normally, about a third at the word. */
	public static float fov() {
		float t = time();
		if (t < 0) return 1.0F;
		float in = ramp(t, 2.4F, WORD_AT);                       // pushed in to the face as the word arrives
		float ease = ramp(t, WORD_AT + 0.5F, WORD_AT + 2.0F);     // loosens a little as you go down
		float out = ramp(t, LENGTH - 1.4F, LENGTH - 0.2F);
		float f = 1.0F - 0.70F * in + 0.22F * ease;
		return f + (1.0F - f) * out;
	}

	/** How far down on their knees the player is, 0..1. */
	public static float kneel() {
		float t = time();
		if (t < 0) return 0.0F;
		float x = (t - (WORD_AT + 0.35F)) / 1.1F;                 // drops fast, lands hard
		x = x < 0 ? 0 : x > 1 ? 1 : x;
		float down = 1 - (1 - x) * (1 - x);
		return down * (1 - ramp(t, LENGTH - 1.5F, LENGTH - 0.1F));
	}

	/** White on the word, 0..1. */
	public static float strike() { float t = time(); return t < WORD_AT || t > WORD_AT + 0.9F ? 0 : 1 - (t - WORD_AT) / 0.9F; }

	/** Opacity of the big word, 0..1. */
	public static float wordAlpha() { float t = time(); return t < WORD_AT ? 0 : 1 - ramp(t, WORD_AT + 1.7F, WORD_AT + 2.4F); }

	/** How many letters of the line have been spoken. */
	public static int lineChars() {
		float t = time();
		if (t < LINE_AT) return 0;
		return Math.min(LINE.length(), (int) ((t - LINE_AT) / LINE_LEN * LINE.length()) + 1);
	}

	public static float lineAlpha() { float t = time(); return t < LINE_AT ? 0 : 1 - ramp(t, LENGTH - 1.3F, LENGTH - 0.5F); }

	/**
	 * Once per frame, before the world is drawn: holds the player's eyes on the Sphere's face (so the
	 * mouse cannot look away), shakes them on the word, and fires the voice at the right moment.
	 */
	public static void frame(Player p) {
		float t = time();
		if (t < 0 || p == null) return;
		if (p.distanceTo(boss) > 64.0F || !p.isAlive()) { startNano = -1; return; }
		if (Float.isNaN(yaw0)) { yaw0 = p.yRot; pitch0 = p.xRot; }
		if (!voiced && t >= VOICE_AT) {
			voiced = true;
			p.world.playSoundAtEntity(null, p, "btavillagers:voice_fall", 4.0F, 1.0F);
		}
		if (!struck && t >= WORD_AT) {
			struck = true;
			p.world.playSoundAtEntity(null, p, "btavillagers:heartbeat", 2.0F, 0.4F);
		}
		if (t > LENGTH - 0.9F) return;                            // the last moment is yours again
		double dx = boss.x - p.x, dz = boss.z - p.z;
		double dy = (boss.y + 1.9) - (p.y + p.getHeadHeight() - 0.75 * kneel());
		float yaw = (float) (Math.atan2(dz, dx) * 180.0 / Math.PI) - 90.0F;
		float pitch = (float) -(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * 180.0 / Math.PI);
		float k = ramp(t, 0.6F, 2.3F);
		float dyaw = yaw - yaw0;
		while (dyaw > 180) dyaw -= 360;
		while (dyaw < -180) dyaw += 360;
		float shake = strike() * 1.6F + (t > 2.4F && t < WORD_AT ? 0.25F * ramp(t, 2.4F, WORD_AT) : 0);
		double n = System.nanoTime() / 1.0E9;
		float y = yaw0 + dyaw * k + (float) Math.sin(n * 61.0) * shake * fov();
		float x = pitch0 + (pitch - pitch0) * k + (float) Math.sin(n * 47.0 + 1.3) * shake * fov();
		p.yRot = p.yRotO = y;
		p.xRot = p.xRotO = x;
	}
}
