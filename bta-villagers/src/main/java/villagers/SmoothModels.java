package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import org.useless.dragonfly.models.entity.StaticEntityModel;
import org.useless.dragonfly.models.entity.mojang.StaticEntityModelMojang;

import java.util.IdentityHashMap;
import java.util.Map;

/** The smooth twins of models, made once each: the player's body in the Grid, and the Grid's shapes. */
@Environment(EnvType.CLIENT)
public final class SmoothModels {
	private SmoothModels() {}
	private static final Map<StaticEntityModel, StaticEntityModel> SMOOTH = new IdentityHashMap<>();
	private static final StaticEntityModel[] SHAPES = new StaticEntityModel[4];

	/** Is the world being drawn the Grid? */
	public static boolean inGrid() {
		Minecraft mc = Minecraft.getMinecraft();
		return mc != null && mc.currentWorld != null && Grid.dim != null && mc.currentWorld.dimension == Grid.dim;
	}

	/** A smooth twin of this model (the same skin and bones), or the model itself if it can't be made. */
	public static StaticEntityModel smooth(StaticEntityModel m) {
		if (!(m instanceof StaticEntityModelMojang) || m instanceof SmoothEntityModel) return m;
		StaticEntityModel s = SMOOTH.get(m);
		if (s == null) {
			try {
				StaticEntityModelMojang mm = (StaticEntityModelMojang) m;
				s = SmoothEntityModel.of(mm.data, mm.inflation, SmoothEntityModel.ROUNDED);
			} catch (Throwable e) {
				Villagers.LOG.warn("Villagers: couldn't make a smooth model: {}", e.toString());
				s = m;
			}
			SMOOTH.put(m, s);
		}
		return s;
	}

	/** A Grid shape, from the plain box model: a sphere, cone, bevelled cube or cylinder. */
	public static StaticEntityModel shape(int kind, StaticEntityModel box) {
		kind &= 3;
		if (SHAPES[kind] == null && box instanceof StaticEntityModelMojang) {
			int mode = kind == MobGridShape.SPHERE ? SmoothEntityModel.SPHERE : kind == MobGridShape.CONE ? SmoothEntityModel.CONE
				: kind == MobGridShape.CUBE ? SmoothEntityModel.BEVEL : SmoothEntityModel.CYLINDER;
			try { SHAPES[kind] = SmoothEntityModel.of(((StaticEntityModelMojang) box).data, 0.0, mode); } catch (Throwable e) { SHAPES[kind] = box; }
		}
		return SHAPES[kind] != null ? SHAPES[kind] : box;
	}
}
