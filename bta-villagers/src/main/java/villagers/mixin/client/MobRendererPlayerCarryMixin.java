package villagers.mixin.client;

import net.minecraft.client.render.entity.MobRendererPlayer;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.world.ICarriable;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import villagers.CarcassCarry;

/**
 * A player holding a carcass is drawn carrying the body in their arms, not the flat item in one hand, at the
 * carcass's true size: the carried-block scale is enlarged and its offset shrunk to match, so the body stays in the
 * same place across the arms.
 */
@Mixin(MobRendererPlayer.class)
public abstract class MobRendererPlayerCarryMixin {
	@Redirect(method = "renderAdditional(Lnet/minecraft/client/render/tessellator/TessellatorGeneral;Lnet/minecraft/core/entity/player/Player;F)V",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/core/entity/player/Player;getHeldObject()Lnet/minecraft/core/world/ICarriable;"))
	private ICarriable vil$carcassInWorld(Player player) {
		CarcassCarry.firstPerson = false;
		return CarcassCarry.heldObject(player);
	}

	@Redirect(method = "drawHeldObject(Lnet/minecraft/core/entity/player/Player;F)V",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/core/entity/player/Player;getHeldObject()Lnet/minecraft/core/world/ICarriable;"))
	private ICarriable vil$carcass(Player player) {
		return CarcassCarry.heldObject(player);
	}

	@Redirect(method = "drawHeldObject(Lnet/minecraft/core/entity/player/Player;F)V",
		at = @At(value = "INVOKE", target = "Lorg/joml/Matrix4f;scale(FFF)Lorg/joml/Matrix4f;"))
	private Matrix4f vil$carcassSize(Matrix4f m, float x, float y, float z) {
		float k = CarcassCarry.scale();
		return m.scale(x * k, y * k, z * k);
	}

	@Redirect(method = "drawHeldObject(Lnet/minecraft/core/entity/player/Player;F)V",
		at = @At(value = "INVOKE", target = "Lorg/joml/Matrix4f;translate(FFF)Lorg/joml/Matrix4f;"))
	private Matrix4f vil$carcassPlace(Matrix4f m, float x, float y, float z) {
		float k = CarcassCarry.scale();
		return m.translate(x / k, y / k, z / k);
	}
}
