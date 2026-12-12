package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.block.model.generic.BlockModelGeneric;
import net.minecraft.client.render.tessellator.TessellatorGeneral;
import net.minecraft.client.render.texture.stitcher.IconCoordinate;
import net.minecraft.core.block.Block;
import net.minecraft.core.util.helper.Side;
import net.minecraft.core.world.World;
import net.minecraft.core.world.WorldSource;
import net.minecraft.core.world.pos.TilePos;
import net.minecraft.core.world.pos.TilePosc;
import org.useless.dragonfly.data.block.BlockModelData;

/**
 * Draws a Foam cell's skin block as its share of the cell's true sphere ({@link FoamMesh}) - curved,
 * seamless with its neighbours, no cube anywhere. A skin block that is not part of any cell (one a
 * player carried off and placed) falls back to an ordinary cube.
 */
@Environment(EnvType.CLIENT)
public class BlockModelFoamSkin extends BlockModelGeneric<BlockLogicFoamSkin> {

	public BlockModelFoamSkin(Block<BlockLogicFoamSkin> block, BlockModelData data) {
		super(block, data);
	}

	@Override
	public boolean render(TessellatorGeneral t, WorldSource world, TilePosc pos) {
		FoamMesh mesh = null;
		try {
			World w = Minecraft.getMinecraft().currentWorld;
			if (w != null && Flaying.foamDim != null && w.dimension == Flaying.foamDim)
				mesh = FoamMesh.forBlock(w.getRandomSeed(), pos.x(), pos.y(), pos.z());
		} catch (Throwable ignored) {
			// fall through to the cube
		}
		if (mesh == null) return super.render(t, world, pos);
		float[] q = mesh.at(pos.x(), pos.y(), pos.z());
		if (q.length == 0) return false;
		TilePos probe = new TilePos();                            // local: chunks may be built off the main thread
		IconCoordinate tex = getParticleTexture(Side.TOP, 0);
		double u0 = tex.getIconUMin(), u1 = tex.getIconUMax(), v0 = tex.getIconVMin(), v1 = tex.getIconVMax();
		double cx = mesh.cell.x + 0.5, cy = mesh.cell.y + 0.5, cz = mesh.cell.z + 0.5;
		for (int o = 0; o < q.length; o += FoamMesh.STRIDE) {
			probe.set((int) q[o + 12], (int) q[o + 13], (int) q[o + 14]);
			t.setLightmapCoord1i(block.getLightIndex(world, probe));
			float s = q[o + 15];
			t.setColorOpaque3f(s, s, s);
			t.addVertexWithUV(cx + q[o], cy + q[o + 1], cz + q[o + 2], u0, v0);
			t.addVertexWithUV(cx + q[o + 3], cy + q[o + 4], cz + q[o + 5], u1, v0);
			t.addVertexWithUV(cx + q[o + 6], cy + q[o + 7], cz + q[o + 8], u1, v1);
			t.addVertexWithUV(cx + q[o + 9], cy + q[o + 10], cz + q[o + 11], u0, v1);
		}
		return true;
	}
}
