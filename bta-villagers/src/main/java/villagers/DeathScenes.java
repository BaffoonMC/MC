package villagers;

import net.minecraft.core.entity.Entity;

/**
 * Death scenes: when the cult kills you, a few painted stills of what it does with you play before the death screen
 * (ScreenDeathScene). Which scene depends on what killed you. The stills are textures/gui/death/<scene>_<n>.png,
 * posed from the mod's own models and painted over; on the ones where you end up on display, FACES gives the
 * gap left for your face (in the still's own 640x400 pixels), and <scene>_<n>_face.png is painted over it.
 *
 * Common code (no client classes): the player's death records the scene here; the client plays it.
 */
public final class DeathScenes {
	private DeathScenes() {}

	public static final String[] SCENES = {"bearer", "apostle", "acolytes", "flayer", "priest"};
	public static final String[][] CAPTIONS = {
		{"It did not hurry. It knew you would stop running.", "The one on its back laughed when it lifted you.",
			"There was room at the top of the stake.", "From up there, you could still see your house."},
		{"He was already looking for a new one.", "He let the old one fall.", "You are lighter than the last one. He likes that."},
		{"They came out of the dark all at once.", "They were gentle with you. That was the worst part.", "By morning you were up on the hill with the others."},
		{"He hummed while he worked.", "He kept the parts he liked.", "What was left, he put up by the road."},
		{"They sang while he worked.", "The Sphere looked at you for a long time.", "Then it looked away. You were not enough."},
	};
	/** Per scene, per still: {x, y, w, h} of your face, or null where it isn't shown. */
	public static final int[][][] FACES = {
		{null, null, {407, 185, 116, 117}, null},
		{null, null, {188, 200, 132, 132}},
		{null, null, {320, 103, 78, 78}},
		{null, null, {216, 117, 84, 83}},
		{null, null, {320, 103, 78, 78}},
	};

	private static volatile int pending = -1;

	public static int index(String scene) {
		for (int i = 0; i < SCENES.length; i++) if (SCENES[i].equals(scene)) return i;
		return -1;
	}

	/** Which scene this killer earns, or -1 for none. */
	public static int sceneFor(Entity killer) {
		if (killer instanceof MobBearer || killer instanceof MobBearerRider) return 0;
		if (killer instanceof MobApostle) return 1;
		if (killer instanceof MobBloodPriest || killer instanceof MobSphere) return 4;
		if (killer instanceof MobCultist) return ((MobCultist) killer).rank() == MobCultist.FLAYER ? 3 : 2;
		return -1;
	}

	/** The player has just been killed by killer. */
	public static void noteDeath(Entity killer) { pending = sceneFor(killer); }

	/** The scene waiting to be played, once: -1 if none. */
	public static int take() { int p = pending; pending = -1; return p; }
}
