package villagers.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.PlayerLocal;
import net.minecraft.core.block.entity.TileEntityFurnace;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import villagers.ScreenBlender;
import villagers.TileEntityBlender;

/** Opening a furnace screen for the Flesh Blender shows the blender's own screen instead. */
@Mixin(PlayerLocal.class)
public abstract class PlayerLocalMixin {
	@Inject(method = "displayFurnaceScreen", at = @At("HEAD"), cancellable = true)
	private void vil$blender(TileEntityFurnace te, CallbackInfo ci) {
		if (te instanceof TileEntityBlender) {
			PlayerLocal self = (PlayerLocal) (Object) this;
			Minecraft.getMinecraft().displayScreen(new ScreenBlender(self.inventory, te));
			ci.cancel();
		}
	}
}
