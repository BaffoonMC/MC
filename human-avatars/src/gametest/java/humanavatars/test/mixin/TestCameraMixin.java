package humanavatars.test.mixin;

import humanavatars.test.TestCamera;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** For filming only: moves the view to the side camera after the game has placed its own. */
@Mixin(Camera.class)
public abstract class TestCameraMixin {
	@Inject(method = "alignWithEntity(F)V", at = @At("TAIL"), require = 0)
	private void humanavatarsTest$sideCamera(float partialTicks, CallbackInfo ci) {
		if (TestCamera.mode != TestCamera.OFF) TestCamera.place((Camera) (Object) this, partialTicks);
	}
}
