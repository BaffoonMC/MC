package io.github.baffoonmc.legacyera;

import net.fabricmc.api.ModInitializer;

public class LegacyEra implements ModInitializer {
	@Override
	public void onInitialize() {
		// Stage 1 is data-driven (world preset, biome overrides, structure tag
		// removals bundled in resources). Code hooks for spawn blocking and
		// recipe removal arrive in later stages.
	}
}
