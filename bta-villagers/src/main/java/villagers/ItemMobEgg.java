package villagers;

import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.util.helper.Side;
import net.minecraft.core.world.World;
import net.minecraft.core.world.pos.TilePosc;

/** A spawn egg for one of the mod's mobs. */
public class ItemMobEgg extends Item {
	private final java.util.function.Function<World, Mob> maker;

	public ItemMobEgg(String key, String texture, int id, java.util.function.Function<World, Mob> maker) {
		super(key, texture, id);
		this.maker = maker;
	}

	@Override
	public boolean onUseOnBlock(ItemStack stack, World world, Player player, TilePosc pos, Side side, double xHit, double yHit) {
		if (world.isClientSide) return true;
		Mob m = maker.apply(world);
		m.setPos(pos.x() + side.offsetX() + 0.5, pos.y() + side.offsetY(), pos.z() + side.offsetZ() + 0.5);
		m.spawnInit();
		if (m instanceof MobCultist) ((MobCultist) m).setPersistent();
		if (m instanceof MobApostle) ((MobApostle) m).setPersistent();
		if (m instanceof MobBlimp) ((MobBlimp) m).setPersistent();
		if (stack.hasCustomName()) m.setNickname(stack.getCustomName());
		world.entityJoinedWorld(m);
		if (player != null) stack.consumeItem(player);
		return true;
	}
}
