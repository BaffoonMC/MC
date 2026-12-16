package humanavatars.mesh;

/** An axis-aligned box in model pixels (y down, front at -z). */
public final class Box {
	public final float x0, y0, z0, x1, y1, z1;

	public Box(float x0, float y0, float z0, float x1, float y1, float z1) {
		this.x0 = Math.min(x0, x1); this.x1 = Math.max(x0, x1);
		this.y0 = Math.min(y0, y1); this.y1 = Math.max(y0, y1);
		this.z0 = Math.min(z0, z1); this.z1 = Math.max(z0, z1);
	}

	public static Box of(CubeData c) { return new Box(c.x0, c.y0, c.z0, c.x1, c.y1, c.z1); }

	public Box grow(float g) { return new Box(x0 - g, y0 - g, z0 - g, x1 + g, y1 + g, z1 + g); }
	public Box y(float a, float b) { return new Box(x0, a, z0, x1, b, z1); }
	public Box x(float a, float b) { return new Box(a, y0, z0, b, y1, z1); }
	public Box z(float a, float b) { return new Box(x0, y0, a, x1, y1, b); }
	public float cx() { return (x0 + x1) / 2; }
	public float cy() { return (y0 + y1) / 2; }
	public float cz() { return (z0 + z1) / 2; }
	public float w() { return x1 - x0; }
	public float h() { return y1 - y0; }
	public float d() { return z1 - z0; }
	public float min(int axis) { return axis == 0 ? x0 : axis == 1 ? y0 : z0; }
	public float max(int axis) { return axis == 0 ? x1 : axis == 1 ? y1 : z1; }
}
