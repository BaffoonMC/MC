package villagers;

import net.minecraft.core.world.World;
import net.minecraft.core.world.chunk.Chunk;
import net.minecraft.core.world.generate.chunk.ChunkGenerator;
import net.minecraft.core.world.generate.chunk.ChunkGeneratorResult;

/** Builds the Cardboard, column by column, from {@link Cardboard#column}. */
public class ChunkGeneratorCardboard extends ChunkGenerator {
	public ChunkGeneratorCardboard(World world) {
		super(world, chunk -> {});
	}

	public static void fill(long seed, int chunkX, int chunkZ, int[] palette, ChunkGeneratorResult out) {
		int[] col = new int[160];
		int x0 = chunkX << 4, z0 = chunkZ << 4;
		for (int x = 0; x < 16; x++)
			for (int z = 0; z < 16; z++) {
				Cardboard.column(seed, x0 + x, z0 + z, col);
				for (int y = 0; y < col.length; y++) if (col[y] != Cardboard.AIR) out.setBlock(x, y, z, palette[col[y]]);
			}
	}

	@Override
	protected ChunkGeneratorResult doBlockGeneration(Chunk chunk) {
		ChunkGeneratorResult result = new ChunkGeneratorResult();
		fill(world.getRandomSeed(), chunk.pos.x, chunk.pos.z, Cardboard.palette(), result);
		return result;
	}
}
