package humanavatars.test;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Method;

/**
 * For filming only: a camera that runs alongside the player, side-on, so the walk and the cape are seen in profile
 * (the player still walks with the keys; only the view is moved, after the game has placed its own camera), or one
 * that circles a point smoothly, a little further round for every picture.
 */
public final class TestCamera {
	private TestCamera() {}

	public static final int OFF = 0, SIDE = 1, ORBIT = 2;
	public static volatile int mode = OFF;
	/** The circle: its middle, radius and eye height (blocks), and the angle at the tick's start and per tick (radians). */
	public static volatile double centreX, centreZ, radius, eyeY, angle, angleStep;
	/** The fraction of a tick the next picture is taken at (the camera follows the player's drawn position). */
	public static volatile float partial;
	/** How far to the player's right (blocks), how high above the feet, and how far the camera looks down (degrees). */
	public static volatile double side = 6.0, up = 1.05;
	public static volatile float pitch = 4f;
	public static volatile int calls, failures;

	private static Method setPosition, setRotation;
	private static boolean vecPosition;
	private static int rotationArgs;
	private static boolean looked;

	public static void place(Camera camera) {
		LocalPlayer p = Minecraft.getInstance().player;
		if (p == null) return;
		try {
			find();
			if (setPosition == null || setRotation == null) { failures++; return; }
			float t = partial;
			double cx, cy, cz;
			float yaw;
			if (mode == ORBIT) {
				double a = angle + angleStep * t;
				cx = centreX + Math.sin(a) * radius;
				cy = eyeY;
				cz = centreZ + Math.cos(a) * radius;
				yaw = (float) (180 - Math.toDegrees(a));
			} else {
				double x = p.xo + (p.getX() - p.xo) * t, y = p.yo + (p.getY() - p.yo) * t, z = p.zo + (p.getZ() - p.zo) * t;
				// the player walks north (towards -z), so their right side faces east (+x): stand there and look west
				cx = x + side;
				cy = y + up;
				cz = z;
				yaw = 90f;
			}
			if (vecPosition) setPosition.invoke(camera, new Vec3(cx, cy, cz));
			else setPosition.invoke(camera, cx, cy, cz);
			if (rotationArgs == 3) setRotation.invoke(camera, yaw, pitch, 0f);
			else setRotation.invoke(camera, yaw, pitch);
			calls++;
		} catch (ReflectiveOperationException | RuntimeException e) {
			if (failures++ == 0) System.out.println("[humanavatars-film] the side camera failed: " + e);
		}
	}

	private static void find() {
		if (looked) return;
		looked = true;
		for (Method m : Camera.class.getDeclaredMethods()) {
			Class<?>[] a = m.getParameterTypes();
			if (m.getName().equals("setPosition")) {
				if (a.length == 3 && a[0] == double.class && a[1] == double.class && a[2] == double.class) { setPosition = m; vecPosition = false; }
				else if (a.length == 1 && a[0] == Vec3.class && setPosition == null) { setPosition = m; vecPosition = true; }
			} else if (m.getName().equals("setRotation") && (a.length == 2 || a.length == 3) && a[0] == float.class && a[1] == float.class
				&& (a.length == 2 || a[2] == float.class)) {
				if (setRotation == null || a.length == 2) { setRotation = m; rotationArgs = a.length; }
			}
		}
		if (setPosition != null) setPosition.setAccessible(true);
		if (setRotation != null) setRotation.setAccessible(true);
		System.out.println("[humanavatars-film] side camera: position " + setPosition + ", rotation " + setRotation);
	}
}
