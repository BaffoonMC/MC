package villagers;

import net.fabricmc.api.ModInitializer;
import net.minecraft.core.net.command.CommandManager;

/** Village generation's start-up: registers /locate village. (The villages themselves come from ChunkDecoratorOverworldMixin.) */
public class VillageInit implements ModInitializer {
	@Override
	public void onInitialize() {
		CommandManager.registerCommand(VillageCommands::register);
		Villagers.LOG.info("Villagers: " + VillagePieces.all().size() + " village pieces ready.");
	}
}
