package villagers.mixin;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.animal.MobCow;
import net.minecraft.core.entity.animal.MobPig;
import net.minecraft.core.entity.animal.MobSheep;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import villagers.Flaying;

/** A dead cow or pig leaves a carcass for the butcher instead of a puff of loose drops (a pig's saddle still falls off). */
@Mixin(Mob.class)
public abstract class MobDeathMixin {
	@Inject(method = "onDeath", at = @At("TAIL"))
	private void flay$cowBody(Entity attacker, CallbackInfo ci) {
		Mob self = (Mob) (Object) this;
		if (self instanceof MobCow && self.world != null && !self.world.isClientSide)
			Flaying.placeCowCarcass(self.world, self.x, self.y, self.z, self.yRot);
		if (self instanceof MobSheep && self.world != null && !self.world.isClientSide) {
			MobSheep sheep = (MobSheep) self;
			Flaying.placeSheepCarcass(self.world, self.x, self.y, self.z, self.yRot,
				sheep.getFleeceColor().blockMeta, !sheep.getSheared());
		}
		if (self instanceof MobPig && self.world != null && !self.world.isClientSide) {
			Flaying.placePigCarcass(self.world, self.x, self.y, self.z, self.yRot);
			if (((MobPig) self).getSaddled()) self.world.dropItem((int) Math.floor(self.x), (int) Math.floor(self.y), (int) Math.floor(self.z), new ItemStack(Items.SADDLE, 1));
		}
	}

	@Inject(method = "dropDeathItems", at = @At("HEAD"), cancellable = true)
	private void flay$noCowDrops(CallbackInfo ci) {
		if ((Object) this instanceof MobCow || (Object) this instanceof MobPig || (Object) this instanceof MobSheep) ci.cancel();
	}
}
