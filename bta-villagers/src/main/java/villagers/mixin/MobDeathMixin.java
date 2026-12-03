package villagers.mixin;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.animal.MobCow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import villagers.Flaying;

/** A dead cow leaves a carcass for the butcher instead of a puff of loose leather. */
@Mixin(Mob.class)
public abstract class MobDeathMixin {
	@Inject(method = "onDeath", at = @At("TAIL"))
	private void flay$cowBody(Entity attacker, CallbackInfo ci) {
		Mob self = (Mob) (Object) this;
		if (self instanceof MobCow && self.world != null && !self.world.isClientSide)
			Flaying.placeCowCarcass(self.world, self.x, self.y, self.z, self.yRot);
	}

	@Inject(method = "dropDeathItems", at = @At("HEAD"), cancellable = true)
	private void flay$noCowDrops(CallbackInfo ci) {
		if ((Object) this instanceof MobCow) ci.cancel();
	}
}
