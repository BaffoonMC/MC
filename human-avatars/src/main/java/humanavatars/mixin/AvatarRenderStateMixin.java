package humanavatars.mixin;

import humanavatars.client.HumanState;
import humanavatars.mesh.Gait;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Room on the player's render state for whether they sprint and stand on the ground, and this frame's gait. */
@Mixin(AvatarRenderState.class)
public abstract class AvatarRenderStateMixin implements HumanState {
	@Unique private boolean humanavatars$sprint;
	@Unique private boolean humanavatars$ground = true;
	@Unique private final Gait.Out humanavatars$gaitOut = new Gait.Out();

	@Override public boolean humanavatars$sprinting() { return humanavatars$sprint; }
	@Override public boolean humanavatars$onGround() { return humanavatars$ground; }
	@Override public void humanavatars$setMotion(boolean sprinting, boolean onGround) { humanavatars$sprint = sprinting; humanavatars$ground = onGround; }
	@Override public Gait.Out humanavatars$gait() { return humanavatars$gaitOut; }
}
