package villagers;

import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.util.helper.DamageType;
import net.minecraft.core.world.World;

/**
 * The acolyte who rides the Bearer: an ordinary cultist in the ordinary robe, ordinary size, sitting upright in
 * the saddle with both hands on the reins. He is his own mob with his own hitbox. He steers - every few seconds,
 * when the quarry is out of reach, he lashes the Bearer into a charge. Kill him and the Bearer runs wild; kill
 * the Bearer and he is thrown, dazed for a moment, then comes at you with his fists.
 */
public class MobBearerRider extends MobCultist {
	private int stun, whipCd = 100;
	private boolean mounted = true;

	public MobBearerRider(World world) {
		super(world);
		this.setRank(ACOLYTE);
		this.setPersistent();
	}

	public boolean wantsMount() { return mounted; }
	public boolean riding() { return this.vehicle instanceof MobBearer; }
	private MobBearer mount() { return this.vehicle instanceof MobBearer ? (MobBearer) this.vehicle : null; }

	@Override public void setRank(int rank) { super.setRank(ACOLYTE); }
	@Override public boolean isChanting() { return this.vehicle == null && super.isChanting(); }
	@Override public boolean isPushable() { return this.vehicle == null && super.isPushable(); }
	@Override public void push(Entity other) { if (this.vehicle == null && other != this.vehicle) super.push(other); }
	@Override public void push(double x, double y, double z) { if (this.vehicle == null) super.push(x, y, z); }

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
				if (b.getTarget() != null && b.getTarget() != this) this.setTarget(b.getTarget());
				Entity t = this.getTarget();
				if (t != null) this.lookAt(t, 30.0F, 30.0F);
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
		MobBearer b = mount();
		if (b != null) b.seat(this);                                   // pinned to the saddle, frame-exact
	}

	/** In the saddle he only steers; on foot (after being thrown) he goes for the nearest player. */
	@Override
	protected Entity findPlayerToAttack() {
		if (this.vehicle != null || stun > 0) return null;
		Player p = this.world.getClosestPlayerToEntity(this, 16.0);
		return p != null && p.getGamemode().hasHostileMobs() && this.canEntityBeSeen(p) ? p : null;
	}

	@Override
	protected void attackEntity(Entity target, float distance) {
		if (this.vehicle != null) return;
		if (this.attackTime <= 0 && distance < 1.8F && Math.abs(target.y - this.y) < 1.5) {
			this.attackTime = 20;
			target.hurt(this, 3, DamageType.COMBAT);
		}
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
