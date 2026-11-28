package warriortale;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.MobRendererPlayer;

/**
 * The stock player renderer, with one change: the body model is swapped
 * for a copy of the game's own steve/alex geometry that grows feet - a
 * foot on each leg with five toes, skin-toned from the player's own face
 * pixels. The feet are children of the leg bones, so they swing with the
 * legs when walking and running. Arms, armor, cape and first-person
 * hands are untouched.
 */
@Environment(EnvType.CLIENT)
public class MobRendererPlayerFeet extends MobRendererPlayer {
	public MobRendererPlayerFeet() {
		super();
		this.setModel("main", "geometry.warriortale.player.feet.steve", 0.0D);
		this.setModel("main.slim", "geometry.warriortale.player.feet.alex", 0.0D);
	}
}
