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
	@Override protected String getDeathSound() { return "btavillagers:rider_death"; }

	private float headYaw, headPitch;
	private boolean lookKnown;

	/** Where he is looking, degrees from the way they are heading (+ to his right). */
	public float lookYaw() { return headYaw; }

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
				if (--whipCd <= 0 && t != null && t.isAlive()) {
					float d = b.distanceTo(t);
					if (d > 6.0F && d < 20.0F && b.canEntityBeSeen(t)) {
						b.charge(t);
						b.whipped();                                           // the reins cracked down on its back
						this.world.playSoundAtEntity(null, this, "btavillagers:rider_whip", 1.3F, 0.9F + this.random.nextFloat() * 0.2F);
						this.world.playSoundAtEntity(null, this, "btavillagers:rider_bark", 1.2F, 1.0F);
						whipCd = 140 + this.random.nextInt(80);
					} else whipCd = 20;
				}
			}
		}
		super.tick();
		MobBearer b = mount();
		if (b != null) {
			b.seat(this);                                              // pinned to the saddle, frame-exact
			look(b);
		}
	}

	/**
	 * In the saddle his head is his own only within reason: it turns smoothly toward whatever the Bearer is
	 * after, never more than a shoulder's turn from where they are heading, and otherwise faces the road. This
	 * overrides every snap and idle glance the ordinary mob logic gave his head this tick, which fought the body
	 * being pinned to the Bearer's and made the head twitch.
	 */
	private void look(MobBearer b) {
		float body = b.yBodyRot, wantYaw = 0.0F, wantPitch = 0.0F;
		Entity t = this.getTarget();
		if (t != null) {
			double dx = t.x - this.x, dz = t.z - this.z, dy = t.y + t.bbHeight * 0.85 - (this.y + 1.45);
			wantYaw = wrap((float) Math.toDegrees(Math.atan2(dz, dx)) - 90.0F - body);
			wantPitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
		}
		wantYaw = Math.max(-55.0F, Math.min(55.0F, wantYaw));
		if (b.charging() || b.windingUp()) wantPitch = Math.max(wantPitch, 28.0F);   // head down into it with the Bearer
		wantPitch = Math.max(-30.0F, Math.min(35.0F, wantPitch));
		headYaw += Math.max(-6.0F, Math.min(6.0F, wantYaw - headYaw));
		headPitch += Math.max(-4.0F, Math.min(4.0F, wantPitch - headPitch));
		this.yRot = body + headYaw;
		this.xRot = headPitch;
		if (!lookKnown) { this.yRotO = this.yRot; this.xRotO = this.xRot; lookKnown = true; }
	}

	/** Keeps his head where it was turned, relative to a body that has just been turned under him. */
	public void followBody(float body) {
		if (lookKnown) this.yRot = body + headYaw;
	}

	private static float wrap(float a) {
		a %= 360.0F;
		if (a >= 180.0F) a -= 360.0F;
		if (a < -180.0F) a += 360.0F;
		return a;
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
