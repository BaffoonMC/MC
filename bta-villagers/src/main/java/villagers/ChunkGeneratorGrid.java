package villagers;

import net.minecraft.core.world.World;
import net.minecraft.core.world.chunk.Chunk;
import net.minecraft.core.world.generate.chunk.ChunkGenerator;
import net.minecraft.core.world.generate.chunk.ChunkGeneratorResult;

/** The Grid's floor, one layer, everywhere; and its shapes, set down as each chunk is finished. */
public class ChunkGeneratorGrid extends ChunkGenerator {
	public ChunkGeneratorGrid(World world) {
		super(world, chunk -> Grid.decorate(world, chunk));
	}

	@Override
	protected ChunkGeneratorResult doBlockGeneration(Chunk chunk) {
		ChunkGeneratorResult result = new ChunkGeneratorResult();
		int x0 = chunk.pos.x << 4, z0 = chunk.pos.z << 4;
		for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) result.setBlock(x, Grid.FLOOR_Y, z, Grid.floorAt(x0 + x, z0 + z));
		return result;
	}
}
