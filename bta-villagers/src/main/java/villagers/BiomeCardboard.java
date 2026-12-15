package villagers;

import net.minecraft.core.world.biome.Biome;

/** The Cardboard's one biome: nothing lives here yet, and its sky is purple. */
public class BiomeCardboard extends Biome {
	public BiomeCardboard(String key) {
		super(key);
		spawnableMonsterList.clear();
		spawnableCreatureList.clear();
		spawnableWaterCreatureList.clear();
		spawnableAmbientCreatureList.clear();
	}

	@Override
	public int getSkyColor(float temperature) { return 0x8A4FD8; }
}
