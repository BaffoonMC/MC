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
import villagers.Corpses;

/**
 * Death for every mob that leaves a body (villagers and their kin, cows, pigs, sheep). The game's own
 * death is left alone - flash, fall and puff - except that nothing drops loose: when the mob is removed
 * its body remains as an entity, and the meat is still on it.
 */
@Mixin(Mob.class)
public abstract class MobDeathMixin {
	@Inject(method = "onDeath", at = @At("TAIL"))
	private void btav$saddle(Entity attacker, CallbackInfo ci) {
		Mob self = (Mob) (Object) this;
		if (self instanceof MobPig && self.world != null && !self.world.isClientSide && ((MobPig) self).getSaddled())
			self.world.dropItem((int) Math.floor(self.x), (int) Math.floor(self.y), (int) Math.floor(self.z), new ItemStack(Items.SADDLE, 1));
	}

	@Inject(method = "dropDeathItems", at = @At("HEAD"), cancellable = true)
	private void btav$noLooseDrops(CallbackInfo ci) {
		if ((Object) this instanceof MobCow || (Object) this instanceof MobPig || (Object) this instanceof MobSheep) ci.cancel();
	}

	/** The game is about to remove the dead mob: its body stays behind, where and how it fell. */
	@Inject(method = "beforeRemove", at = @At("HEAD"))
	private void btav$becomeBody(CallbackInfo ci) {
		Mob self = (Mob) (Object) this;
		if (Corpses.kindOf(self) < 0 || self.world == null || self.world.isClientSide || self.getHealth() > 0) return;
		Corpses.becomeBody(self);
	}
}
