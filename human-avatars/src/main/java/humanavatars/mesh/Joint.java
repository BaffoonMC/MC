package humanavatars.mesh;

/** A hinge inside a body part: a pivot, the axis it turns about, and which of the rig's angles turns it (times scale). */
public final class Joint {
	public final float px, py, pz, ax, ay, az, scale;
	public final int angle;

	public Joint(float px, float py, float pz, float ax, float ay, float az, int angle, float scale) {
		float l = (float) Math.sqrt(ax * ax + ay * ay + az * az);
		this.px = px; this.py = py; this.pz = pz;
		this.ax = ax / l; this.ay = ay / l; this.az = az / l;
		this.angle = angle; this.scale = scale;
	}
}
