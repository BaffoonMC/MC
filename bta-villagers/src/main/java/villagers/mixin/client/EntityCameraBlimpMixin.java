package villagers.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.render.camera.EntityCameraThirdPersonRear;
import net.minecraft.core.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import villagers.MobBlimp;

/**
 * Flying your own blimp in third person, the camera sits well back, behind the whole of it: the game sets it five
 * blocks behind you and only stops it at blocks, never at entities, which put it inside the gondola and the balloon's
 * rigging. (It still stops at blocks, as before.) And it rides 3 blocks higher, so looking ahead you see out over the
 * balloon, not into the back of it.
 */
@Mixin(EntityCameraThirdPersonRear.class)
public abstract class EntityCameraBlimpMixin {
	private static boolean vil$flying() {
		Player p = Minecraft.getMinecraft().thePlayer;
		return p != null && p.vehicle instanceof MobBlimp && ((MobBlimp) p.vehicle).owned();
	}

	@ModifyConstant(method = "getCameraDistance", constant = @Constant(intValue = 5))
	private int vil$blimpDistance(int d) { return vil$flying() ? 12 : d; }

	@Inject(method = "getY(F)D", at = @At("RETURN"), cancellable = true)
	private void vil$blimpLift(float partialTick, CallbackInfoReturnable<Double> cir) {
		if (vil$flying()) cir.setReturnValue(cir.getReturnValue() + 3.0);
	}
}
