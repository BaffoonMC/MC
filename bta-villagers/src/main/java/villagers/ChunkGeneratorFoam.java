package villagers;

import net.minecraft.core.block.Blocks;
import net.minecraft.core.world.World;
import net.minecraft.core.world.chunk.Chunk;
import net.minecraft.core.world.generate.chunk.ChunkGenerator;
import net.minecraft.core.world.generate.chunk.ChunkGeneratorResult;

/** Builds the Foam: asks {@link Foam} what belongs at every block of the chunk and writes it down. */
public class ChunkGeneratorFoam extends ChunkGenerator {

	public ChunkGeneratorFoam(World world) {
		super(world, new ChunkDecoratorFoam(world));
	}

	/** Block id for each of Foam's material codes. */
	static int[] palette() {
		int flesh = Flaying.foamFlesh != null ? Flaying.foamFlesh.id() : Blocks.NETHERRACK.id();
		int bone = Flaying.foamBone != null ? Flaying.foamBone.id() : Blocks.MARBLE.id();
		int lumen = Flaying.foamLumen != null ? Flaying.foamLumen.id() : Blocks.GLOWSTONE.id();
		int meat = Flaying.fleshBlock != null ? Flaying.fleshBlock.id() : flesh;
		int eye = Flaying.fleshEye != null ? Flaying.fleshEye.id() : meat;
		int[] p = new int[32];
		p[Foam.AIR] = 0;
		p[Foam.FLESH] = flesh;
		p[Foam.BONE] = bone;
		p[Foam.LINE_FLESH] = meat;
		p[Foam.LINE_BONE] = bone;
		p[Foam.LINE_EYE] = meat;
		p[Foam.EYE] = Flaying.foamEye != null ? Flaying.foamEye.id() : eye;
		p[Foam.LINE_STAR] = Blocks.BASALT.id();
		p[Foam.STAR] = Flaying.foamStar != null ? Flaying.foamStar.id() : Blocks.GLOWSTONE.id();
		p[Foam.LUMEN] = lumen;
		p[Foam.FLOOR_FLESH] = flesh;
		p[Foam.FLOOR_BONE] = bone;
		p[Foam.FLOOR_EYE] = flesh;
		p[Foam.FLOOR_STAR] = Blocks.BASALT.id();
		p[Foam.BEDROCK] = Blocks.BEDROCK.id();
		p[Foam.ORE_COAL] = Blocks.ORE_COAL_BASALT.id();
		p[Foam.ORE_IRON] = Blocks.ORE_IRON_BASALT.id();
		p[Foam.ORE_GOLD] = Blocks.ORE_GOLD_BASALT.id();
		p[Foam.ORE_REDSTONE] = Blocks.ORE_REDSTONE_BASALT.id();
		p[Foam.ORE_LAPIS] = Blocks.ORE_LAPIS_BASALT.id();
		p[Foam.ORE_DIAMOND] = Blocks.ORE_DIAMOND_BASALT.id();
		p[Foam.SKIN_FLESH] = Flaying.skinFlesh != null ? Flaying.skinFlesh.id() : meat;
		p[Foam.SKIN_BONE] = Flaying.skinBone != null ? Flaying.skinBone.id() : bone;
		p[Foam.SKIN_NIGHT] = Flaying.skinNight != null ? Flaying.skinNight.id() : Blocks.BASALT.id();
		return p;
	}

	/** Fills one chunk's worth of blocks. Static and world-free so it can be exercised on its own. */
	public static void fill(long seed, int chunkX, int chunkZ, int[] palette, ChunkGeneratorResult out) {
		Foam.Region region = new Foam.Region(seed, chunkX, chunkZ);
		int x0 = chunkX << 4, z0 = chunkZ << 4;
		for (int x = 0; x < 16; x++)
			for (int z = 0; z < 16; z++)
				for (int y = 0; y <= Foam.TOP; y++) {
					int id = palette[region.at(x0 + x, y, z0 + z)];
					if (id != 0) out.setBlock(x, y, z, id);
				}
	}

	@Override
	protected ChunkGeneratorResult doBlockGeneration(Chunk chunk) {
		ChunkGeneratorResult result = new ChunkGeneratorResult();
		fill(world.getRandomSeed(), chunk.pos.x, chunk.pos.z, palette(), result);
		return result;
	}
}
