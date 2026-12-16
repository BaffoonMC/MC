package villagers;

import net.minecraft.client.render.worldtype.WorldTypeFX;
import net.minecraft.core.world.World;
import net.minecraft.core.world.type.WorldType;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** The Grid, as you see it: black, a hint of deep blue at the horizon, no clouds, no ground below. */
public class WorldTypeFXGrid extends WorldTypeFX {
	public WorldTypeFXGrid(WorldType type) {
		super(type);
		setHasClouds(false);
		setHasGround(false);
		setHasAurora(false);
	}

	@Override
	public Vector3fc getFogColor(World world, double x, double y, double z, float a, float partialTick) {
		return new Vector3f(0.01F, 0.03F, 0.06F);
	}
}
