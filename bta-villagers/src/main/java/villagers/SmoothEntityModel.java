package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.useless.dragonfly.data.entity.mojang.EntityGeometryMojangData;
import org.useless.dragonfly.models.entity.mojang.StaticEntityModelMojang;


/**
 * An entity model drawn smooth: the same bones, the same skin, the same animation as the model it's made from, but
 * every box rounded off - a rounded box for a body part, or a true sphere, cone or cylinder for the Grid's shapes -
 * finely subdivided, with normals that follow the curve, so the light rolls round it instead of stopping at edges.
 * <p>
 * It lets the game build each bone's boxes as usual, reads back the quads it wrote (each quad two triangles of 27-byte
 * vertices: position, uv, normal, bone), and writes in their place the subdivided, rounded version, keeping their
 * corners' uvs. So it needs nothing of how the game lays faces out: only the quads.
 */
@Environment(EnvType.CLIENT)
public class SmoothEntityModel extends StaticEntityModelMojang {
	public static final int ROUNDED = SmoothMesh.ROUNDED, SPHERE = SmoothMesh.SPHERE, CONE = SmoothMesh.CONE, BEVEL = SmoothMesh.BEVEL, CYLINDER = SmoothMesh.CYLINDER;
	/** How the model being built is shaped (read during the super constructor, which runs before this class's fields). */
	private static int buildMode = ROUNDED;

	private SmoothEntityModel(EntityGeometryMojangData data, double inflation) { super(data, inflation); }

	public static SmoothEntityModel of(EntityGeometryMojangData data, double inflation, int mode) {
		synchronized (SmoothEntityModel.class) {
			buildMode = mode;
			try { return new SmoothEntityModel(data, inflation); } finally { buildMode = ROUNDED; }
		}
	}

	@Override
	protected void renderBone(TessellatorEntity t, BoneEntry entry) {
		int p0 = t.data.position(), c0 = t.vertexCount;
		super.renderBone(t, entry);
		SmoothMesh.rebuild(t, p0, c0, entry.bone().cubes, buildMode);
	}

}
