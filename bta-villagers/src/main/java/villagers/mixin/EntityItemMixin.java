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
	@Inject(method = "tick", at = @At("HEAD"), cancellable = true, require = 1)
	private void vil$cullBrokenStacks(CallbackInfo ci) {
		EntityItem self = (EntityItem) (Object) this;
		if (self.item == null || self.item.stackSize <= 0) {
			self.remove();
			ci.cancel();
		}
	}

	/**
	 * The crash fires inside a HEALTHY item's clump scan when a neighbour's
	 * stack is null - the neighbour's own tick guard may not have run yet.
	 * So before vanilla scans, sweep the same radius and remove any broken
	 * item; the vanilla loop then skips them via its isAlive() check.
	 */
	@Inject(method = "clumpToNearbyStack", at = @At("HEAD"), require = 1)
	private void vil$sweepBrokenNeighbours(CallbackInfo ci) {
		EntityItem self = (EntityItem) (Object) this;
		if (self.world == null || self.bb == null) return;
		org.joml.primitives.AABBd box = new org.joml.primitives.AABBd(
			self.bb.minX - 0.75, self.bb.minY - 0.75, self.bb.minZ - 0.75,
			self.bb.maxX + 0.75, self.bb.maxY + 0.75, self.bb.maxZ + 0.75);
		for (Object o : self.world.getEntitiesWithinAABB(EntityItem.class, box)) {
			if (!(o instanceof EntityItem e)) continue;
			if (e.item == null || e.item.stackSize <= 0) e.remove();
		}
	}
}
