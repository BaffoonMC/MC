package humanavatars.client;

import humanavatars.mesh.Gait;

/** Extra things this mod keeps on a player's render state (added to the game's AvatarRenderState by a mixin). */
public interface HumanState {
	boolean humanavatars$sprinting();
	boolean humanavatars$onGround();
	void humanavatars$setMotion(boolean sprinting, boolean onGround);
	/** The gait worked out for this frame's pose (never null). */
	Gait.Out humanavatars$gait();
}
