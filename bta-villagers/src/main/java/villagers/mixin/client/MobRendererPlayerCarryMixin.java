package villagers.mixin.client;

import net.minecraft.client.render.entity.MobRendererPlayer;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.world.ICarriable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import villagers.CarcassCarry;

/** A player holding a carcass is drawn carrying the body in their arms, not the flat item in one hand. */
@Mixin(MobRendererPlayer.class)
public abstract class MobRendererPlayerCarryMixin {
	@Redirect(method = {"drawHeldObject(Lnet/minecraft/core/entity/player/Player;F)V",
		"renderAdditional(Lnet/minecraft/client/render/tessellator/TessellatorGeneral;Lnet/minecraft/core/entity/player/Player;F)V"},
		at = @At(value = "INVOKE", target = "Lnet/minecraft/core/entity/player/Player;getHeldObject()Lnet/minecraft/core/world/ICarriable;"))
	private ICarriable vil$carcass(Player player) {
		return CarcassCarry.heldObject(player);
	}
}
