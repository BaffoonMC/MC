package villagers.mixin.client;

import net.minecraft.client.render.RenderGlobal;
import net.minecraft.client.render.camera.ICamera;
import net.minecraft.client.world.WorldClient;
import net.minecraft.core.world.pos.TilePosc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import villagers.Flaying;

/** No black outline around a body: it is still there to click, break and carry, it just never
 *  looks like a block. The world's raytrace uses the selection box untouched; only the drawing goes. */
@Mixin(RenderGlobal.class)
public abstract class RenderGlobalMixin {

	@Shadow private WorldClient world;

	@Inject(method = "drawTileSelectionBoxRaw", at = @At("HEAD"), cancellable = true)
	private void btavillagers$noCarcassOutline(ICamera camera, TilePosc pos, double x, double y, double z, CallbackInfo ci) {
		if (this.world != null && Flaying.kindOf(this.world.getBlockType(pos)) >= 0) ci.cancel();
	}
}
