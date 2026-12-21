package villagers;

import net.minecraft.core.entity.Entity;

/**
 * Death scenes: when the cult kills you, a few painted stills of what it does with you play before the death screen
 * (ScreenDeathScene). Which scene depends on what killed you. The stills are textures/gui/death/<scene>_<n>.png,
 * posed from the mod's own models and painted over. Where you are in the picture, <scene>_<n>.quads lists every face
 * of you it shows (the four corners on the picture, the square of skin for each) so the game draws you from your own
 * skin, and <scene>_<n>_over.png - the picture with you cut out of it, and the blood - goes back over the top.
 *
 * Common code (no client classes): the player's death records the scene here; the client plays it.
 */
public final class DeathScenes {
	private DeathScenes() {}

	public static final String[] SCENES = {"bearer", "apostle", "acolytes", "flayer", "priest", "bearer_spear", "bearer_drag"};
	public static final String[][] CAPTIONS = {
		{"It did not hurry. It knew you would stop running.", "The one on its back laughed when it lifted you.",
			"There was room at the top of the stake.", "From up there, you could still see your house."},
		{"He was already looking for a new one.", "He let the old one fall.", "You are lighter than the last one. He likes that."},
		{"They came out of the dark all at once.", "They stood over you and laughed. They could not stop.",
			"They were gentle with you. That was the worst part.", "One of them took your face off. Slowly, so it would come away whole.",
			"By morning you were up on the hill with the others."},
		{"He hummed while he worked.", "He kept the parts he liked.", "What was left, he put up by the road."},
		{"They sang while he worked.", "The Sphere looked at you for a long time.", "Then it looked away. You were not enough."},
		{"The one on its back had brought a spear this time.", "It went in under your ribs and came out of your back.",
			"They held you up high, so the others could see.", "They left you at the edge of your village, facing home."},
		{"The rope caught you by the ankle.", "It dragged you all the way to the hill. You felt every stone.",
			"It hung you from its spike by your feet, under the other one.", "It carried you for days. You swayed with every step."},
	};
	/** The Bearer has three: the stake, the spear, the rope - one of them, at random, each time. */
	private static final int[] BEARER_SCENES = {0, 5, 6};
	private static volatile int pending = -1;
	/** The Bearer that did it: its head (0-3) and what it carried on its stake (0-4), so the pictures show that one. */
	private static volatile int pendingHead, pendingTrophy;
	/** The last of the cult to hurt the player, and when: a fall it knocked you into still counts as its kill. */
	private static Entity lastHit;
	private static long lastHitAt;
	private static final long HIT_GRACE_MS = 8000L;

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

	/** The player has just been hurt by attacker. */
	public static void noteHit(Entity attacker) {
		if (sceneFor(attacker) < 0) return;
		lastHit = attacker;
		lastHitAt = System.currentTimeMillis();
	}

	/** The player has just been killed by killer - or by a fall, the void, lava, after the cult hit them a moment ago. */
	public static void noteDeath(Entity killer) {
		Entity k = killer;
		if (sceneFor(k) < 0 && lastHit != null && System.currentTimeMillis() - lastHitAt < HIT_GRACE_MS) k = lastHit;
		lastHit = null;
		pending = sceneFor(k);
		if (pending == 0) pending = BEARER_SCENES[(int) (Math.random() * BEARER_SCENES.length)];
		MobBearer b = k instanceof MobBearer ? (MobBearer) k : k instanceof MobBearerRider && k.vehicle instanceof MobBearer ? (MobBearer) k.vehicle : null;
		if (b != null) { pendingHead = b.headVariant(); pendingTrophy = b.trophy(); }
		else { pendingHead = (int) (Math.random() * 4); pendingTrophy = (int) (Math.random() * 5); }
	}

	/** The scene waiting to be played, once: -1 if none. */
	public static int take() { int p = pending; pending = -1; return p; }

	/** The Bearer's head and trophy, for the scene just taken. */
	public static int head() { return Math.max(0, Math.min(3, pendingHead)); }
	public static int trophy() { return Math.max(0, Math.min(4, pendingTrophy)); }

	/** The picture for a still: the Bearer's own shots come in one per head and trophy. */
	public static String still(int scene, int panel, int head, int trophy) {
		if (scene == 0 && panel == 0) return "bearer_1_h" + head + "_t" + trophy;
		if (scene == 0 && panel == 3) return "bearer_4_h" + head + "_d" + (trophy == 4 ? 1 : 0);
		if (scene == 5 && panel == 0) return "bearer_spear_1_h" + head;                  // its face shows: the one that did it
		if (scene == 6 && panel == 2) return "bearer_drag_3_h" + head;
		if (scene == 2) return panel == 0 ? "acolytes_1" : panel == 1 ? "acolytes_laugh" : panel == 2 ? "acolytes_2" : panel == 3 ? "acolytes_peel" : "acolytes_3";
		return SCENES[scene] + "_" + (panel + 1);
	}
}
