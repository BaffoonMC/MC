package villagers;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.util.helper.DamageType;
import net.minecraft.core.world.World;
import org.joml.primitives.AABBd;

/**
 * The bungee acolyte: dropped head-first on a rope from the cult's blimp (MobBlimp) to take whoever is under it.
 *
 *  - Marking: a red sigil burns on the ground where it means to come down. Up in the gondola the jumper (part of the
 *    blimp's model till now) gets up from the back bench and stands over the trapdoor as it swings open - and here this
 *    entity takes his place, stood where he stood.
 *  - Dropping: out through the trapdoor feet first, tumbling over to head-down, down the rope fast, arms reaching.
 *  - Grabbing: at the bottom it takes whoever is standing on the sigil - you, or a villager - and they ride up with it.
 *    Off the sigil by then, and it gets nothing.
 *  - Hauled up: back up to the trapdoor, over its edge and upright, and he's the jumper on the bench again. A villager is taken aboard and gone; you are let go at the top, a long way up.
 *    Hit it while it holds you and kill it, and you drop from wherever you are.
 *
 * A villager under the mark freezes in fear; you can still step off it.
 *
 * It is an ordinary acolyte otherwise, robe and face, drawn upside down on its rope (MobRendererBungee). Should the
 * blimp be lost while it hangs there, it falls and fights on as any acolyte would.
 *
 * Synced: byte 16 its state, int 17 the rope's top (1/16 block), int 18 the ground it marks (1/16 block).
 */
public class MobBungee extends MobCultist {
	public static final int MARK = 0, DROP = 1, GRAB = 2, RISE = 3, FREE = 4, CLIMB = 5;
	private static final int DATA_STATE = 16, DATA_TOP = 17, DATA_GROUND = 18;
	public static final int MARK_TIME = 50, GRAB_TIME = 8;
	/** Ticks it takes to tumble over, feet-first out of the trapdoor to head-down. */
	public static final int TUMBLE = 10, CLIMB_TIME = 9;
	/** How far its head hangs below its feet, the model drawn upside down: the rope ties on there. */
	public static final double LENGTH = 2.0;
	private MobBlimp blimp;
	private Entity meant;
	private double tx, tz;
	private int timer;
	/** What it came back up with, for the blimp to decide what to do next. */
	private int took = MobBlimp.MISSED;
	/** Either side: ticks since its state last changed, for the tumble out of the hatch. */
	private int seenState = -1, stateTicks;

	public MobBungee(World world) {
		super(world);
		this.setRank(ACOLYTE);
		this.setSize(0.6F, (float) LENGTH);
	}

	@Override
	protected void defineSynchedData() {
		super.defineSynchedData();
		this.entityData.define(DATA_STATE, (byte) FREE, Byte.class);
		this.entityData.define(DATA_TOP, 0, Integer.class);
		this.entityData.define(DATA_GROUND, 0, Integer.class);
	}

	public int state() { return this.entityData.getByte(DATA_STATE); }
	public double ropeTop() { return this.entityData.getInt(DATA_TOP) / 16.0; }
	public double groundY() { return this.entityData.getInt(DATA_GROUND) / 16.0; }
	public boolean attached() { return state() != FREE; }
	public float stateTime() { return timer; }
	/** Standing up in the gondola at the open trapdoor, looking down, just before it goes (hidden before that). */
	public boolean showing() { int s = state(); return s != MARK || stateTicks >= MARK_TIME - 10; }

	/** How far over it has turned, 0 feet-down to 1 head-down: it comes out of the trapdoor feet first and tumbles. */
	public float tumble(float partialTick) {
		int s = state();
		if (s == DROP) return Math.min(1.0F, (stateTicks + partialTick) / TUMBLE);
		if (s == CLIMB) return 1.0F - Math.min(1.0F, (stateTicks + partialTick) / CLIMB_TIME);   // over the edge of the hatch, upright again
		return s == MARK || s == FREE ? 0.0F : 1.0F;
	}
	private void setState(int s) { this.entityData.set(DATA_STATE, (byte) s); timer = 0; }

	/** Hung from the blimp over (x, z): the sigil on the ground at groundY, the rope from top. */
	public void hangFrom(MobBlimp from, Entity target, double x, double z, double groundY, double top) {
		blimp = from; meant = target; tx = x; tz = z;
		this.entityData.set(DATA_TOP, (int) Math.round(top * 16.0));
		this.entityData.set(DATA_GROUND, (int) Math.round(groundY * 16.0));
		this.setPos(x, top + 0.29, z);
		this.yRot = this.yBodyRot = from.yRot;
		setState(MARK);
	}

	// ---- held on its rope, not walking ----
	@Override public void moveEntityWithHeading(float strafe, float forward) { if (!attached()) super.moveEntityWithHeading(strafe, forward); }
	@Override protected void updateAI() { if (!attached()) super.updateAI(); }
	@Override public void knockBack(Entity attacker, int damage, double dx, double dz) { if (!attached()) super.knockBack(attacker, damage, dx, dz); }
	@Override public boolean isPushable() { return !attached() && super.isPushable(); }
	@Override public void push(Entity other) { if (!attached() && other != this.passenger) super.push(other); }
	@Override public void push(double x, double y, double z) { if (!attached()) super.push(x, y, z); }
	@Override protected boolean canDespawn() { return false; }
	@Override public boolean isChanting() { return false; }

	@Override
	public void tick() {
		super.tick();
		int seen = state();
		if (seen != seenState) { seenState = seen; stateTicks = 0; } else stateTicks++;
		if (this.world.isClientSide) return;
		int s = state();
		if (s == FREE) return;
		if (blimp == null || !blimp.isAlive() || blimp.removed) { cut(); return; }
		timer++;
		// up in the gondola it stands on the deck over the open trapdoor; down below, its head hangs at your chest
		double top = ropeTop() + 0.29, low = groundY() + 0.85;                  // stood on the deck; at your chest
		double under = ropeTop() - 1.7;                                          // hauled up till its ankles are back in the hatch
		this.xd = this.yd = this.zd = 0;
		this.fallDistance = 0;
		switch (s) {
			case MARK:
				this.setPos(tx, top, tz);
				freeze();
				if (timer == MARK_TIME - 12) this.world.playSoundAtEntity(null, this, "btavillagers:cultist_idle", 1.6F, 1.25F);
				if (timer >= MARK_TIME) {
					setState(DROP);
					this.world.playSoundAtEntity(null, this, "btavillagers:bungee_zip", 2.0F, 1.0F);
					blimp.lurch(0.05);
				}
				break;
			case DROP: {
				freeze();
				double y = Math.max(low, this.y - 0.6);
				this.setPos(tx, y, tz);
				if (y <= low) { setState(GRAB); grab(); }
				break;
			}
			case GRAB:
				this.setPos(tx, low, tz);
				if (timer >= GRAB_TIME) {
					setState(RISE);
					this.world.playSoundAtEntity(null, this, "btavillagers:bungee_haul", 1.8F, 1.0F);
				}
				break;
			case RISE: {
				double y = Math.min(under, this.y + 0.34);
				this.setPos(tx, y, tz);
				if (y >= under) { release(); setState(CLIMB); }
				break;
			}
			case CLIMB: {                                                     // pulled up over the hatch's edge, turning upright
				double y = Math.min(top, this.y + (top - under) / CLIMB_TIME);
				this.setPos(tx, y, tz);
				if (timer >= CLIMB_TIME) aboard();
				break;
			}
		}
		if (this.passenger != null) positionRider();
	}

	/** A villager under the mark freezes where it stands until it's taken (you can still step off it). */
	private void freeze() {
		if (!(meant instanceof MobVillager) || !meant.isAlive() || meant.vehicle != null) return;
		double dx = meant.x - tx, dz = meant.z - tz;
		if (dx * dx + dz * dz < 4.0) { meant.xd = 0; meant.zd = 0; meant.setPos(tx + dx * 0.8, meant.y, tz + dz * 0.8); }
	}

	/** Whoever is standing on the mark: whoever it meant, if they're still there; else anyone. */
	private void grab() {
		AABBd box = new AABBd(tx - 0.9, groundY() - 0.5, tz - 0.9, tx + 0.9, groundY() + 2.2, tz + 0.9);
		Entity got = null;
		for (Entity e : this.world.getEntitiesWithinAABB(Entity.class, box)) {
			if (!e.isAlive() || e == this || e.vehicle != null || e.passenger != null) continue;
			boolean ok = (e instanceof Player && ((Player) e).getGamemode().hasHostileMobs())
				|| (e instanceof MobVillager && !(e instanceof MobCultist));
			if (!ok) continue;
			if (got == null || e == meant) got = e;
		}
		if (got == null) {                                                // nobody there: a disappointed mutter, back up empty
			this.world.playSoundAtEntity(null, this, "btavillagers:cultist_idle", 1.4F, 0.7F);
			return;
		}
		got.hurt(this, 2, DamageType.COMBAT);
		if (!got.isAlive()) return;
		got.startRiding(this);
		this.world.playSoundAtEntity(null, this, "btavillagers:rider_cheer", 1.8F, 1.1F);
	}

	/** At the hatch: a villager pulled in through it, you let go a long way up. */
	private void release() {
		Entity p = this.passenger;
		took = p instanceof Player ? MobBlimp.TOOK_PLAYER : p != null ? MobBlimp.TOOK_VILLAGER : MobBlimp.MISSED;
		if (p != null) {
			this.ejectRider();
			if (p instanceof Player) {
				p.xd = (this.random.nextDouble() - 0.5) * 0.5; p.zd = (this.random.nextDouble() - 0.5) * 0.5; p.yd = 0.1;
				this.world.playSoundAtEntity(null, this, "btavillagers:rider_cheer", 2.0F, 0.9F);
			} else {
				this.world.playSoundAtEntity(null, p, "btavillagers:cultist_hurt", 1.4F, 1.4F);
				p.remove();                                                   // gone up into the dark with them
			}
		}
	}

	/** Back aboard: the jumper on the blimp again. */
	private void aboard() {
		if (blimp != null) blimp.bungeeDone(this, took);
		this.remove();
	}

	/** The rope's gone: it drops whoever it holds and falls, and fights on as an acolyte. */
	public void cut() { cut(false); }

	/** ... or, if the blimp is going down with him on it (dead), falls dead. */
	public void cut(boolean dead) {
		if (this.passenger != null) this.ejectRider();
		if (blimp != null) blimp.bungeeDone(this, MobBlimp.LOST);
		blimp = null;
		if (this.world.isClientSide || this.removed) return;
		MobCultist c = new MobCultist(this.world);
		c.setRank(ACOLYTE);
		c.setPos(this.x, this.y, this.z);
		c.yRot = this.yRot;
		c.setHealthRaw(Math.max(1, this.getHealth()));
		this.world.entityJoinedWorld(c);
		this.remove();
		if (dead) c.hurt(null, 1000, net.minecraft.core.util.helper.DamageType.FALL);
	}

	@Override
	public void positionRider() {
		Entity p = this.passenger;
		if (p == null) return;
		// held round the chest, its head at your shoulder: your feet a little under its head
		double feet = this.y - 1.05;
		p.setPos(this.x, feet + p.heightOffset, this.z + 0.12);
		// and where it was last tick, from where we were: the game draws everything between the two, so if the one
		// you're held by and you don't move together tick to tick, you judder against it (and your view shakes).
		// Whichever of us the world ticks first, this keeps you moving exactly with it
		p.xo = this.xo; p.yo = this.yo - 1.05 + p.heightOffset; p.zo = this.zo + 0.12;
		p.xd = p.yd = p.zd = 0;
		p.fallDistance = 0;
		if (p instanceof Mob) {                                                  // held facing it, not turning about
			Mob m = (Mob) p;
			m.yBodyRot = this.yBodyRot + 180.0F; m.yBodyRotO = this.yBodyRotO + 180.0F;
		}
	}

	@Override
	public boolean hurt(Entity attacker, int damage, DamageType type) {
		if (attacker == this.passenger && attacker instanceof Mob && !(attacker instanceof Player)) return false;
		if (attached() && type == DamageType.FALL) return false;
		if (attacker instanceof MobBlimp) return false;
		return super.hurt(attacker, damage, type);
	}

	@Override
	public void onDeath(Entity attacker) {
		if (this.passenger != null) this.ejectRider();                    // you drop from wherever it was
		if (blimp != null) blimp.bungeeDone(this, MobBlimp.LOST);
		blimp = null;
		if (!this.world.isClientSide) this.entityData.set(DATA_STATE, (byte) FREE);
		super.onDeath(attacker);
	}

	@Override
	public void readAdditionalSaveData(com.mojang.nbt.tags.CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		this.entityData.set(DATA_STATE, (byte) FREE);                     // reloaded off its rope: an acolyte on the ground
	}
}
