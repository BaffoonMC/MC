package villagers;

import net.minecraft.core.block.Blocks;
import net.minecraft.core.world.World;
import net.minecraft.core.world.chunk.Chunk;
import net.minecraft.core.world.generate.chunk.ChunkDecorator;

/**
 * The generator writes blocks straight into the chunk, which never lights them. So once the chunk is
 * in the world this walks it and re-places every glowing block (the suns, the wall cysts, the stars)
 * the ordinary way, which is what makes them actually shine.
 */
public class ChunkDecoratorFoam implements ChunkDecorator {
	private final World world;

	public ChunkDecoratorFoam(World world) {
		this.world = world;
	}

	@Override
	public void decorate(Chunk chunk) {
		try {
			int lumen = Flaying.foamLumen != null ? Flaying.foamLumen.id() : -1;
			int star = Flaying.foamStar != null ? Flaying.foamStar.id() : Blocks.GLOWSTONE.id();
			int x0 = chunk.pos.x << 4, z0 = chunk.pos.z << 4;
			for (int x = 0; x < 16; x++)
				for (int z = 0; z < 16; z++)
					for (int y = 1; y < Foam.TOP; y++) {
						int id = chunk.getBlockID(x, y, z);
						if (id != lumen && id != star) continue;
						world.setBlockRaw(x0 + x, y, z0 + z, 0);
						world.setBlockWithNotify(x0 + x, y, z0 + z, id);
					}
		} catch (Throwable t) {
			System.out.println("[btavillagers] Foam lighting pass failed: " + t);
		}
	}
}
