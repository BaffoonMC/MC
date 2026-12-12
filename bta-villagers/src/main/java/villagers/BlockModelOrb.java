package villagers;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.block.model.generic.BlockModelGeneric;
import net.minecraft.client.render.tessellator.TessellatorGeneral;
import net.minecraft.client.render.texture.stitcher.IconCoordinate;
import net.minecraft.core.block.Block;
import net.minecraft.core.block.BlockLogic;
import net.minecraft.core.util.helper.Side;
import net.minecraft.core.world.WorldSource;
import net.minecraft.core.world.pos.TilePos;
import net.minecraft.core.world.pos.TilePosc;
import org.useless.dragonfly.data.block.BlockModelData;

/**
 * A block drawn as a ball: the Foam's own blocks have no corners. One full-block-wide sphere, wrapped
 * in the block's texture (twice around), lit from whichever neighbouring space each part faces.
 */
@Environment(EnvType.CLIENT)
public class BlockModelOrb<T extends BlockLogic> extends BlockModelGeneric<T> {
	private static final int LON = 8, LAT = 5;
	/** Per quad: 4 x (x, y, z, u, v) on a unit-diameter ball centred on 0, then shade, then facing (0-5: -x +x -y +y -z +z). */
	private static final float[][] QUADS = new float[LON * LAT][22];
	private static final int[][] OFF = {{-1, 0, 0}, {1, 0, 0}, {0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}};

	static {
		int n = 0;
		for (int b = 0; b < LAT; b++)
			for (int s = 0; s < LON; s++) {
				double la0 = -Math.PI / 2 + Math.PI * b / LAT, la1 = -Math.PI / 2 + Math.PI * (b + 1) / LAT;
				double lo0 = 2 * Math.PI * s / LON, lo1 = 2 * Math.PI * (s + 1) / LON;
				double[][] c = {{la1, lo0}, {la0, lo0}, {la0, lo1}, {la1, lo1}};
				double[][] p = new double[4][5];
				double mx = 0, my = 0, mz = 0;
				double uA = (s * 2.0 / LON) % 1.0, uB = uA + 2.0 / LON;
				for (int k = 0; k < 4; k++) {
					double la = c[k][0], lo = c[k][1];
					p[k][0] = 0.5 * Math.cos(la) * Math.cos(lo);
					p[k][1] = 0.5 * Math.sin(la);
					p[k][2] = 0.5 * Math.cos(la) * Math.sin(lo);
					p[k][3] = k < 2 ? uA : uB;
					p[k][4] = 1.0 - (la + Math.PI / 2) / Math.PI;
				}
				// direction this patch faces: the middle of its latitude band and longitude slice
				double lam = (la0 + la1) / 2, lom = (lo0 + lo1) / 2;
				mx = Math.cos(lam) * Math.cos(lom); my = Math.sin(lam); mz = Math.cos(lam) * Math.sin(lom);
				// visible side faces outward: counter-clockwise seen from outside (Newell normal copes with the pole triangles)
				double nx = 0, ny = 0, nz = 0;
				for (int k = 0; k < 4; k++) {
					double[] a = p[k], b2 = p[(k + 1) & 3];
					nx += (a[1] - b2[1]) * (a[2] + b2[2]);
					ny += (a[2] - b2[2]) * (a[0] + b2[0]);
					nz += (a[0] - b2[0]) * (a[1] + b2[1]);
				}
				boolean flip = nx * mx + ny * my + nz * mz < 0;
				float[] q = QUADS[n++];
				for (int k = 0; k < 4; k++) {
					double[] v = p[flip ? 3 - k : k];
					for (int i = 0; i < 5; i++) q[k * 5 + i] = (float) v[i];
				}
				q[20] = (float) (0.72 + 0.28 * my + 0.06 * Math.abs(mz) - 0.06 * Math.abs(mx));
				double axm = Math.abs(mx), aym = Math.abs(my), azm = Math.abs(mz);
				q[21] = aym >= axm && aym >= azm ? (my < 0 ? 2 : 3) : axm >= azm ? (mx < 0 ? 0 : 1) : (mz < 0 ? 4 : 5);
			}
	}


	public BlockModelOrb(Block<T> block, BlockModelData data) {
		super(block, data);
	}

	@Override
	public boolean render(TessellatorGeneral t, WorldSource world, TilePosc pos) {
		int x = pos.x(), y = pos.y(), z = pos.z();
		int best = -1;
		TilePos probe = new TilePos();                            // locals: chunks may be built off the main thread
		int[] light = new int[6];
		for (int d = 0; d < 6; d++) {
			int nx = x + OFF[d][0], ny = y + OFF[d][1], nz = z + OFF[d][2];
			if (world.isBlockOpaqueCube(nx, ny, nz)) { light[d] = -1; continue; }
			probe.set(nx, ny, nz);
			light[d] = block.getLightIndex(world, probe) & 0xFF;
			if (best < 0 || light[d] > best) best = light[d];
		}
		if (best < 0) return false;                               // buried: nothing can see it
		IconCoordinate tex = getParticleTexture(Side.TOP, 0);
		double u0 = tex.getIconUMin(), du = tex.getIconUMax() - u0, v0 = tex.getIconVMin(), dv = tex.getIconVMax() - v0;
		double cx = x + 0.5, cy = y + 0.5, cz = z + 0.5;
		for (float[] q : QUADS) {
			int l = light[(int) q[21]];
			t.setLightmapCoord1i((byte) (l < 0 ? best : l));
			t.setColorOpaque3f(q[20], q[20], q[20]);
			for (int k = 0; k < 20; k += 5)
				t.addVertexWithUV(cx + q[k], cy + q[k + 1], cz + q[k + 2], u0 + du * q[k + 3], v0 + dv * q[k + 4]);
		}
		return true;
	}

	@Override
	public void renderStandalone(TessellatorGeneral t, int data, byte lightmap) {
		IconCoordinate tex = getParticleTexture(Side.TOP, data);
		double u0 = tex.getIconUMin(), du = tex.getIconUMax() - u0, v0 = tex.getIconVMin(), dv = tex.getIconVMax() - v0;
		t.startDrawingQuads();
		t.setLightmapCoord1i(lightmap);
		for (float[] q : QUADS) {
			t.setColorOpaque3f(q[20], q[20], q[20]);
			for (int k = 0; k < 20; k += 5)
				t.addVertexWithUV(q[k], q[k + 1], q[k + 2], u0 + du * q[k + 3], v0 + dv * q[k + 4]);
		}
		t.draw();
	}
}
