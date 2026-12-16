package villagers;

import net.minecraft.core.world.biome.Biome;

/** The Grid's one biome: nothing lives here, and its sky is black. */
public class BiomeGrid extends Biome {
	public BiomeGrid(String key) {
		super(key);
		spawnableMonsterList.clear();
		spawnableCreatureList.clear();
		spawnableWaterCreatureList.clear();
		spawnableAmbientCreatureList.clear();
	}

	@Override
	public int getSkyColor(float temperature) { return 0x03060C; }
}
