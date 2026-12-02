package worldedit;

import net.fabricmc.api.ModInitializer;
import net.minecraft.core.net.command.CommandManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import turniplabs.halplibe.HalpLibe;

/**
 * WorldEdit-style building commands for Better than Adventure.
 *
 * Type the classic double-slash forms in chat: //pos1, //pos2, //set stone,
 * //replace dirt stone, //walls planks, //sphere glass 10, //hsphere glass 12,
 * //cyl stone 6 4, //hcyl brick 8 5, //undo. Every command also works spelled
 * out under /we (for example "/we sphere stone 10") in case a chat screen
 * swallows the double slash.
 */
public class WorldEditBta implements ModInitializer {
	public static final String MOD_ID = HalpLibe.registerMod("worldedit", true);
	public static final Logger LOG = LoggerFactory.getLogger("WorldEditBta");

	@Override
	public void onInitialize() {
		CommandManager.registerCommand(new WeCommands());
		CommandManager.registerServerCommand(new WeCommands());
		LOG.info("WorldEdit for BTA ready: //pos1 //pos2 //set //replace //walls //sphere //hsphere //cyl //hcyl //undo");
	}
}
