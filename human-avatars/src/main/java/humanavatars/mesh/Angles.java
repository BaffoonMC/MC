package humanavatars.mesh;

/** The rig's angles, in radians, by slot. Elbows bend forward when negative; knees bend back when positive; ankles point the toes down when positive. */
public final class Angles {
	private Angles() {}

	public static final int ELBOW_R = 0, ELBOW_L = 1, KNEE_R = 2, KNEE_L = 3, ANKLE_R = 4, ANKLE_L = 5,
		FINGERS_R = 6, FINGERS_L = 7, THUMB_R = 8, THUMB_L = 9, COUNT = 10;
}
