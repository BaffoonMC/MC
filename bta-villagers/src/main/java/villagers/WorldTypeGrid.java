package villagers;

import net.minecraft.core.world.World;
import net.minecraft.core.world.biome.Biome;
import net.minecraft.core.world.biome.Biomes;
import net.minecraft.core.world.biome.provider.BiomeProvider;
import net.minecraft.core.world.biome.provider.BiomeProviderSingleBiome;
import net.minecraft.core.world.generate.chunk.ChunkGenerator;
import net.minecraft.core.world.type.WorldType;

/** The Grid: always midnight (stars in the black), no floor below the floor - step off its edge and you fall forever. */
public class WorldTypeGrid extends WorldType {
	public WorldTypeGrid(String languageKey) {
		super(Properties.of(languageKey).brightnessRamp(net.minecraft.core.world.type.overworld.WorldTypeOverworld.createLightRamp())
			.withNoFloor().withNoAurora().bounds(0, 255, 0));
	}

	private static Biome biome() { return Grid.biome != null ? Grid.biome : Biomes.OVERWORLD_PLAINS; }

	@Override public BiomeProvider createBiomeProvider(World world) { return new BiomeProviderSingleBiome(world, biome(), 0.5, 0.5, 0.5); }
	@Override public Biome[] allBiomes() { return new Biome[]{biome()}; }
	@Override public ChunkGenerator createChunkGenerator(World world) { return new ChunkGeneratorGrid(world); }
	@Override public boolean isValidSpawn(World world, int x, int y, int z) { return true; }
	@Override public float getCelestialAngle(World world, long tick, float partialTick) { return 0.5F; }
	@Override public int getSkyDarken(World world, long tick, float partialTick) { return 11; }
}
