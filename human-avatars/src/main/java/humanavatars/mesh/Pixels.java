package humanavatars.mesh;

/** A texture's pixels, as far as the 3D overlay needs them: how solid each one is. */
public interface Pixels {
	int width();
	int height();
	/** Alpha 0..255 at pixel x, y (0 outside the texture). */
	int alpha(int x, int y);

	/** Pixels at least this solid stand out as blocks. */
	int SOLID = 16;
}
