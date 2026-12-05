package villagers.mixin.client;

import net.minecraft.client.render.entity.MobRendererBiped;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.world.ICarriable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import villagers.CarcassCarry;

/** A player holding a carcass gets the carrying pose: both arms forward under the body. */
@Mixin(MobRendererBiped.class)
public abstract class MobRendererBipedCarryMixin {
	@Redirect(method = "setupAnimations", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/entity/Mob;getHeldObject()Lnet/minecraft/core/world/ICarriable;"))
	private ICarriable vil$carcass(Mob mob) {
		return CarcassCarry.heldObject(mob);
	}
}
