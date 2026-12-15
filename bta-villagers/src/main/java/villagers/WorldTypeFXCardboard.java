package villagers;

import net.minecraft.client.render.worldtype.WorldTypeFX;
import net.minecraft.core.world.World;
import net.minecraft.core.world.type.WorldType;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** The Cardboard, as you see it: a lilac haze at the horizon, no clouds, nothing below but more of it. */
public class WorldTypeFXCardboard extends WorldTypeFX {
	public WorldTypeFXCardboard(WorldType type) {
		super(type);
		setHasClouds(false);
		setHasGround(false);
		setHasAurora(false);
	}

	@Override
	public Vector3fc getFogColor(World world, double x, double y, double z, float a, float partialTick) {
		return new Vector3f(0.62F, 0.44F, 0.86F);
	}
}
