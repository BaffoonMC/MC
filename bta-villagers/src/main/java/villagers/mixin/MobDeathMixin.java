package villagers.mixin;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.animal.MobCow;
import net.minecraft.core.entity.animal.MobPig;
import net.minecraft.core.entity.animal.MobSheep;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.item.Items;
import net.minecraft.core.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import villagers.Corpses;

/**
 * Death, made seamless for every mob that leaves a carcass (villagers and their kin, cows, pigs, sheep):
 * no loose drops; the fall plays out while the body is turned square and slid onto its resting cell,
 * bleeding; at removal the carcass replaces it; and the white puff never happens.
 */
@Mixin(Mob.class)
public abstract class MobDeathMixin {
	private boolean btav$planned;
	private int btav$cx, btav$cz;
	private float btav$yaw;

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

	private void btav$plan(Mob self) {
		btav$yaw = Corpses.settledYaw(self.yBodyRot);
		int[] c = Corpses.restingCell(self.world, self, btav$yaw);
		btav$cx = c[0]; btav$cz = c[1];
		btav$planned = true;
	}

	/** Each tick of the fall: turn square, slide onto the resting cell, bleed. */
	@Inject(method = "baseTick", at = @At("HEAD"))
	private void btav$settle(CallbackInfo ci) {
		Mob self = (Mob) (Object) this;
		int kind = Corpses.kindOf(self);
		if (kind < 0 || self.world == null || self.getHealth() > 0) return;
		if (!btav$planned) btav$plan(self);
		float diff = ((btav$yaw - self.yBodyRot) % 360.0F + 540.0F) % 360.0F - 180.0F;
		self.yBodyRot += diff * 0.3F;
		self.yRot = self.yBodyRot;
		double[] t = Corpses.feetTarget(kind, btav$cx, btav$cz, btav$yaw);
		self.xd *= 0.3; self.zd *= 0.3;
		self.setPos(self.x + (t[0] - self.x) * 0.22, self.y, self.z + (t[1] - self.z) * 0.22);
		double p = Math.min(1.0, self.deathTime / 18.0);                  // the wound follows the body down
		double[] f = Corpses.fallen(kind, self.yBodyRot);
		self.world.spawnParticle("reddust", self.x + f[0] * p + (self.world.rand.nextDouble() - 0.5) * 0.3,
			self.y + 0.25 + (1.0 - p) * 0.5, self.z + f[1] * p + (self.world.rand.nextDouble() - 0.5) * 0.3, 0.0, 0.0, 0.0, 0, false);
	}

	/** The game is about to remove the body: the carcass takes its place. */
	@Inject(method = "beforeRemove", at = @At("HEAD"))
	private void btav$becomeBody(CallbackInfo ci) {
		Mob self = (Mob) (Object) this;
		if (Corpses.kindOf(self) < 0 || self.world == null || self.world.isClientSide || self.getHealth() > 0) return;
		if (!btav$planned) btav$plan(self);
		Corpses.becomeBody(self, btav$cx, btav$cz, btav$yaw);
	}

	/** A body doesn't vanish in a puff: the death smoke is skipped for these mobs, every other particle passes. */
	@Redirect(method = "baseTick", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/core/world/World;spawnParticle(Ljava/lang/String;DDDDDDIZ)V"))
	private void btav$noPuff(World w, String name, double x, double y, double z, double dx, double dy, double dz, int data, boolean far) {
		Mob self = (Mob) (Object) this;
		if ("explode".equals(name) && self.getHealth() <= 0 && Corpses.kindOf(self) >= 0) return;
		w.spawnParticle(name, x, y, z, dx, dy, dz, data, far);
	}
}
