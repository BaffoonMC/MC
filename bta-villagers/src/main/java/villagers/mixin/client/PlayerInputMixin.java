package villagers.mixin.client;

import net.minecraft.client.input.PlayerInput;
import net.minecraft.core.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import villagers.SphereCutscene;

/** While the Sphere speaks, the player's legs are not their own. */
@Mixin(PlayerInput.class)
public abstract class PlayerInputMixin {
	@Shadow public float moveStrafe;
	@Shadow public float moveForward;
	@Shadow public boolean jump;
	@Shadow public boolean sneak;

	@Inject(method = "tick", at = @At("TAIL"))
	private void vil$held(Player player, CallbackInfo ci) {
		if (!SphereCutscene.locked()) return;
		this.moveStrafe = 0.0F;
		this.moveForward = 0.0F;
		this.jump = false;
		this.sneak = false;
	}
}
