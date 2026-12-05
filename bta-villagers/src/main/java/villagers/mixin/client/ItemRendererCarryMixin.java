package villagers.mixin.client;

import net.minecraft.client.entity.player.PlayerLocal;
import net.minecraft.client.render.ItemRenderer;
import net.minecraft.core.world.ICarriable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import villagers.CarcassCarry;

/** In first person, a carcass in hand is shown carried in front of you, like a carried chest. */
@Mixin(ItemRenderer.class)
public abstract class ItemRendererCarryMixin {
	@Redirect(method = "renderItemInFirstPerson", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/player/PlayerLocal;getHeldObject()Lnet/minecraft/core/world/ICarriable;"))
	private ICarriable vil$carcass(PlayerLocal player) {
		CarcassCarry.firstPerson = true;
		return CarcassCarry.heldObject(player);
	}
}
