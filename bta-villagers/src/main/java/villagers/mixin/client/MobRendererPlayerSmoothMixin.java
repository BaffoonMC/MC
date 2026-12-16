package villagers.mixin.client;

import net.minecraft.client.render.entity.MobRendererPlayer;
import net.minecraft.core.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.useless.dragonfly.models.entity.StaticEntityModel;
import villagers.SmoothModels;

/** In the Grid, players are drawn smooth: the same skin and the same moves, on a rounded, shaded body. */
@Mixin(value = MobRendererPlayer.class, remap = false)
public abstract class MobRendererPlayerSmoothMixin {
	@Inject(method = "getActiveModel(Lnet/minecraft/core/entity/player/Player;Z)Lorg/useless/dragonfly/models/entity/StaticEntityModel;", at = @At("RETURN"), cancellable = true)
	private void vil$smooth(Player p, boolean b, CallbackInfoReturnable<StaticEntityModel> cir) {
		if (SmoothModels.inGrid()) cir.setReturnValue(SmoothModels.smooth(cir.getReturnValue()));
	}

	@Inject(method = "getActiveModel(Lnet/minecraft/core/entity/player/Player;)Lorg/useless/dragonfly/models/entity/StaticEntityModel;", at = @At("RETURN"), cancellable = true)
	private void vil$smooth2(Player p, CallbackInfoReturnable<StaticEntityModel> cir) {
		if (SmoothModels.inGrid()) cir.setReturnValue(SmoothModels.smooth(cir.getReturnValue()));
	}
}
