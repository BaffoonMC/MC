package villagers.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.net.handler.PacketHandlerClient;
import net.minecraft.core.net.packet.PacketContainerOpen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import villagers.TileEntityBlender;

/** On a server, a furnace window titled as the Flesh Blender opens the blender's screen. */
@Mixin(PacketHandlerClient.class)
public abstract class PacketHandlerClientMixin {
	@Inject(method = "handleContainerOpen", at = @At("HEAD"), cancellable = true)
	private void vil$blender(PacketContainerOpen p, CallbackInfo ci) {
		if (p.inventoryType != 2 || !TileEntityBlender.TITLE.equals(p.windowTitle)) return;
		Minecraft mc = Minecraft.getMinecraft();
		if (mc == null || mc.thePlayer == null) return;
		mc.thePlayer.displayFurnaceScreen(new TileEntityBlender());
		mc.thePlayer.containerMenu.containerId = p.windowId;
		ci.cancel();
	}
}
