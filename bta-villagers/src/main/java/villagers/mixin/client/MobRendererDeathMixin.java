package villagers.mixin.client;

import net.minecraft.client.render.entity.MobRenderer;
import net.minecraft.client.render.tessellator.TessellatorGeneral;
import net.minecraft.core.entity.Mob;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import villagers.Corpses;
import villagers.MobVillager;

/**
 * The fall matches the body it becomes. Animals keep the game's own roll onto their side - that is how
 * their carcasses lie. Villagers (and their kin) fall onto their backs instead, as their carcass lies.
 * The red death tint is the game's own for a dying mob; only the stand-in drawn for a lying body goes without it.
 */
@Mixin(MobRenderer.class)
public abstract class MobRendererDeathMixin {
	private static Mob btav$drawing;

	@Inject(method = "preRenderTransform", at = @At("HEAD"))
	private void btav$which(Mob mob, double x, double y, double z, float yaw, float partialTick, CallbackInfo ci) {
		btav$drawing = mob;
	}

	@Redirect(method = "preRenderTransform", at = @At(value = "INVOKE", target = "Lorg/joml/Matrix4f;rotateZ(F)Lorg/joml/Matrix4f;"))
	private Matrix4f btav$fall(Matrix4f m, float angle) {
		return btav$drawing instanceof MobVillager ? m.rotateX(angle) : m.rotateZ(angle);
	}

	@Redirect(method = "render(Lnet/minecraft/client/render/tessellator/TessellatorGeneral;Lnet/minecraft/core/entity/Mob;DDDFF)V",
		at = @At(value = "FIELD", target = "Lnet/minecraft/core/entity/Mob;deathTime:I", opcode = 180))
	private int btav$noDeathTint(Mob m) {
		return Corpses.isStandIn(m) ? 0 : m.deathTime;                  // a body lying there is not red; a mob dying is
	}
}
