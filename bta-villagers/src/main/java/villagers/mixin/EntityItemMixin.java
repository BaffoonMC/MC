package villagers.mixin;

import net.minecraft.core.entity.EntityItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Crash guard: some mods occasionally spawn a dropped item whose stack is
 * null, and the first time another dropped item tries to clump with it the
 * game dies with an NPE in clumpToNearbyStack. Any such broken item entity
 * is removed the moment it ticks, before anything can touch it - which
 * also cleans ones already saved in the world.
 */
@Mixin(EntityItem.class)
public abstract class EntityItemMixin {
	@Inject(method = "tick", at = @At("HEAD"), cancellable = true)
	private void vil$cullBrokenStacks(CallbackInfo ci) {
		EntityItem self = (EntityItem) (Object) this;
		if (self.item == null || self.item.stackSize <= 0) {
			self.remove();
			ci.cancel();
		}
	}
}
