package villagers.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.container.ScreenInventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.client.entity.player.PlayerLocal;
import villagers.Flaying;

/** With a body in your arms the inventory stays shut until you put it down. */
@Mixin(Minecraft.class)
public abstract class MinecraftCarryMixin {
	@Shadow public PlayerLocal thePlayer;

	@Inject(method = "getInventoryScreen", at = @At("HEAD"), cancellable = true)
	private void vil$handsFull(CallbackInfoReturnable<ScreenInventory> cir) {
		if (thePlayer != null && Flaying.carriedCarcass(thePlayer) != null) {
			thePlayer.sendStatusMessage("Your arms are full - put the body down first.");
			cir.setReturnValue(null);
		}
	}
}
