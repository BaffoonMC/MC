package villagers;

import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.world.World;

/**
 * The cultist who rides the Bearer: a Blood Priest in the saddle - ordinary-sized, his own mob with his own
 * hitbox. From up there he throws blood, casts his hook (so the line drags you in to the Bearer's feet), calls
 * up Filth, and whips the Bearer into a charge. Kill him and it runs wild; kill it and he is thrown, dazed
 * for a moment, and carries on on foot.
 */
public class MobBearerRider extends MobBloodPriest {
	private int stun, whipCd = 100;
	private boolean mounted = true;

	public MobBearerRider(World world) {
		super(world);
	}

	public boolean wantsMount() { return mounted; }
	private MobBearer mount() { return this.vehicle instanceof MobBearer ? (MobBearer) this.vehicle : null; }

	@Override protected boolean canDespawn() { return false; }

	/** Thrown from a dying Bearer. */
	public void thrown(MobBearer from) {
		mounted = false;
		stun = 50;
		this.xd = (this.random.nextDouble() - 0.5) * 0.6;
		this.yd = 0.35;
		this.zd = (this.random.nextDouble() - 0.5) * 0.6;
		if (!this.world.isClientSide) this.world.playSoundAtEntity(null, this, "btavillagers:body_thud", 1.0F, 1.2F);
	}

	@Override
	protected boolean isMovementCeased() {
		return this.vehicle != null || stun > 0 || super.isMovementCeased();
	}

	@Override
	public void tick() {
		if (!this.world.isClientSide) {
			if (stun > 0) {
				stun--;
				this.setTarget(null);
				if (this.random.nextInt(4) == 0)
					this.world.spawnParticle("smoke", this.x, this.y + 1.9, this.z, 0, 0.03, 0, 0, false);
			}
			MobBearer b = mount();
			if (b != null) {
				// the two hunt as one
				if (b.getTarget() != null && b.getTarget() != this) this.setTarget(b.getTarget());
				else if (this.getTarget() != null) b.setTarget(this.getTarget());
				Entity t = this.getTarget();
				if (--whipCd <= 0 && t != null && t.isAlive()) {
					float d = b.distanceTo(t);
					if (d > 6.0F && d < 20.0F && b.canEntityBeSeen(t)) {
						b.charge(t);
						whipCd = 140 + this.random.nextInt(80);
					} else whipCd = 20;
				}
			}
		}
		super.tick();
	}

	@Override
	public void onDeath(Entity attacker) {
		MobBearer b = mount();
		super.onDeath(attacker);
		if (b != null && !this.world.isClientSide) b.riderDied();
	}

	@Override
	public boolean interact(Player player) {
		if (!this.world.isClientSide) player.sendStatusMessage("\"It carries me. I carry the word.\"");
		return true;
	}

	@Override
	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		tag.putBoolean("BearerMounted", mounted);
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		mounted = !tag.containsKey("BearerMounted") || tag.getBoolean("BearerMounted");
	}
}
