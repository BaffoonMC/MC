package villagers;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.IItemHolding;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.item.Items;
import net.minecraft.core.util.helper.DamageType;
import net.minecraft.core.world.World;
import org.joml.primitives.AABBd;

/**
 * The Defendor: a villager who took up the sword. Arms at his sides, iron blade in hand.
 * He doesn't trade - he stands watch. Strike him, or any villager near him, and he answers for it.
 */
public class MobDefendor extends MobVillager implements IItemHolding {
	private final ItemStack sword = new ItemStack(Items.TOOL_SWORD_IRON, 1);
	private Entity foe;
	private int calmDown;

	public MobDefendor(World world) {
		super(world);
		this.setTextureIdentifier(Villagers.MOD_ID, "defendor");
		this.setSkinVariant(this.random.nextInt(5)); // one of the five villager faces
	}

	@Override public ItemStack getHeldItem() { return sword; }
	@Override public void setHeldItem(ItemStack stack) {}
	@Override public boolean isLeftHanded() { return false; }

	@Override
	public boolean interact(Player player) {
		if (!this.world.isClientSide) player.sendStatusMessage("The Defendor stands watch.");
		return true;
	}

	@Override
	public boolean hurt(Entity attacker, int damage, DamageType type) {
		boolean did = super.hurt(attacker, damage, type);
		if (did && attacker != null && attacker != this && !this.world.isClientSide) setFoe(attacker);
		return did;
	}

	private void setFoe(Entity e) {
		foe = e;
		calmDown = 400; // twenty seconds of grudge
		this.setTarget(e instanceof Mob ? (Mob) e : e instanceof Player ? (Player) e : null);
	}

	@Override
	protected void updateAI() {
		super.updateAI();
		if (this.world.isClientSide) return;
		// take up the cause of any villager struck nearby
		if (foe == null && this.tickCount % 20 == 0) {
			AABBd box = new AABBd(this.x - 12, this.y - 6, this.z - 12, this.x + 12, this.y + 6, this.z + 12);
			for (MobVillager v : this.world.getEntitiesWithinAABB(MobVillager.class, box)) {
				if (v.vilLastAttacker != null && v.vilLastAttackerTicks > 0 && v.vilLastAttacker != this) {
					setFoe(v.vilLastAttacker);
					break;
				}
			}
		}
		if (foe == null) return;
		if (calmDown-- <= 0 || !foe.isAlive() || this.distanceTo(foe) > 24.0F) {
			foe = null;
			this.setTarget(null);
			return;
		}
		if (this.getTarget() == null) this.setTarget(foe instanceof Mob ? (Mob) foe : foe instanceof Player ? (Player) foe : null);
		if (this.attackTime <= 0 && this.distanceTo(foe) < 2.2F) {
			this.attackTime = 16;
			foe.hurt(this, 5, DamageType.COMBAT); // an iron sword's worth
		}
	}

	@Override
	public void onDeath(Entity attacker) {
		super.onDeath(attacker);
		if (!this.world.isClientSide && this.world.rand.nextInt(10) == 0)
			this.world.dropItem((int) this.x, (int) this.y, (int) this.z, new ItemStack(Items.TOOL_SWORD_IRON, 1));
	}
}
