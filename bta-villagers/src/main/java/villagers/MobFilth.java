package villagers;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.monster.MobMonster;
import net.minecraft.core.util.helper.DamageType;
import net.minecraft.core.world.World;

/**
 * Filth: a fist-sized piece of the Sphere that got loose - a little ball of flesh with its face, crawling
 * fast and biting ankles. Weak alone. A Blood Priest calls them up a few at a time, and the ones he calls
 * fall apart again after a while; in the Foam they simply live.
 */
public class MobFilth extends MobMonster {
	private int lifetime = -1;

	public MobFilth(World world) {
		super(world);
		this.setSize(0.7F, 0.7F);
		this.moveSpeed = 1.15F;
		this.attackStrength = 2;
		this.setHealthRaw(this.getMaxHealth());
	}

	/** Called up by a priest: lasts about forty seconds. */
	public void summoned() { lifetime = 700 + this.random.nextInt(200); }

	@Override public int getMaxHealth() { return 8; }
	@Override public String getLivingSound() { return null; }
	@Override protected String getHurtSound() { return "mob.slimeattack"; }
	@Override protected String getDeathSound() { return "mob.slimeattack"; }
	@Override protected void dropDeathItems() {
		if (Flaying.fleshRaw != null && this.random.nextInt(3) == 0)
			this.world.dropItem((int) Math.floor(this.x), (int) Math.floor(this.y), (int) Math.floor(this.z), new net.minecraft.core.item.ItemStack(Flaying.fleshRaw, 1));
	}

	@Override
	public void tick() {
		super.tick();
		if (this.world.isClientSide || lifetime < 0) return;
		if (--lifetime <= 0) {
			for (int i = 0; i < 10; i++)
				this.world.spawnParticle("reddust", this.x + (this.random.nextDouble() - 0.5) * 0.8, this.y + this.random.nextDouble() * 0.7, this.z + (this.random.nextDouble() - 0.5) * 0.8, 0.0, 0.0, 0.0, 0, false);
			this.remove();
		}
	}

	/** It lunges the last little way, like something thrown. */
	@Override
	protected void attackEntity(Entity target, float distance) {
		if (distance > 1.6F && distance < 4.0F && this.onGround && this.random.nextInt(8) == 0) {
			double dx = target.x - this.x, dz = target.z - this.z, d = Math.sqrt(dx * dx + dz * dz);
			if (d > 0.01) { this.xd = dx / d * 0.55; this.zd = dz / d * 0.55; this.yd = 0.36; }
			return;
		}
		if (this.attackTime <= 0 && distance < 1.5F && target.bb.maxY > this.bb.minY && target.bb.minY < this.bb.maxY) {
			this.attackTime = 16;
			target.hurt(this, this.attackStrength, DamageType.COMBAT);
		}
	}

	@Override
	public boolean hurt(Entity attacker, int damage, DamageType type) {
		if (attacker instanceof MobCultist || attacker instanceof MobFilth) return false;
		return super.hurt(attacker, damage, type);
	}
}
