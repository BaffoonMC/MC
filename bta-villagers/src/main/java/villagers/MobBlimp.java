package villagers;

import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.MobFlying;
import net.minecraft.core.entity.monster.Enemy;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.item.Items;
import net.minecraft.core.util.helper.DamageType;
import net.minecraft.core.util.helper.MathHelper;
import net.minecraft.core.world.World;
import org.joml.primitives.AABBd;

/**
 * The cult's blimp (tools/blimp_art.py): a balloon of sewn hides with a gondola slung under it, an acolyte at the bow.
 * It comes out at night and drifts high over the land, slow, the propeller beating. When it finds you - or, failing
 * you, a villager - it works its way overhead and drops a bungee acolyte (MobBungee) to take you: first a red sigil on
 * the ground where it means to come down; the jumper, sat at the back of the gondola with his rope, gets up and stands
 * over the trapdoor in its floor as it swings open, and goes through it. Step off the mark and it grabs nothing. A roof over your head
 * keeps it off you altogether.
 *
 * It flies like a ship, not a fly: it turns, then the propeller drives it the way it faces - momentum, wide turns, a
 * reverse thrust to stop - and it looks ahead to climb before hills. Hunting, it makes up its mind as it goes: it
 * swings part way round you first (or comes straight in), sometimes makes a pass straight over without stopping, then comes in, slows, stops
 * with the hatch over you and drops. Miss, and it often goes again at once; get someone, and it pulls away, idles off
 * at a distance a while, and comes back for more. Kill its jumper and it has no one left to drop. At dawn it climbs
 * away and is gone.
 *
 * Shoot it down: hurt badly it starts to sink, smoking, and when it dies the balloon bursts and the gondola comes down,
 * the crew thrown out dead. Fire does it double harm.
 */
public class MobBlimp extends MobFlying implements Enemy {
	private static final double CRUISE = 24.0;                     // above its flight level (see updateLevel)
	/** Top speeds (blocks a tick): idling about, circling you, coming in, pulling away, leaving. */
	private static final double PATROL_V = 0.14, CIRCLE_V = 0.27, APPROACH_V = 0.27, RETREAT_V = 0.23, LEAVE_V = 0.2;
	/** What it's doing. */
	private static final int PATROL = 0, CIRCLE = 1, APPROACH = 2, HOLD = 3, RETREAT = 4, LEAVE = 5;
	/** What came of a drop (MobBungee tells it). */
	public static final int MISSED = 0, TOOK_PLAYER = 1, TOOK_VILLAGER = 2, LOST = 3;
	private int mode = PATROL, modeT, misses, blocked, comeBack;
	private double circled, circleLaps, lastAng, awayX, awayZ, huntX, huntZ;
	private boolean returning;
	private int circleDir = 1;
	private boolean feint, hasJumper = true;
	/** Client side: the balloon's lean into a turn, the gondola's swing on speeding up and slowing, the propeller's turn. */
	public float bank, bankO, swing, swingO, prop, propO, climb, climbO;
	private double lastFwd;
	private static final int DATA_HATCH = 16, DATA_JUMPER = 17;
	private static final int DATA_CRASH = 18;
	/** Where the jumper is: sat on the back bench, up and stood over the hatch, or gone (he's the bungee now). */
	public static final int SEATED = 0, STANDING = 1, GONE = 2;
	/** Client side: how far open the trapdoor is (0 shut, 1 open), and how far up the jumper is (0 sat, 1 stood). */
	public float hatch, hatchO, up, upO;
	private int lastJumper;
	private int crashT;
	private float propLeft, propPitch;
	private boolean fled;
	private float spin;
	/** Client side: how far gone it is, falling - the balloon folding, the gondola swinging up. */
	public float crash, crashO;
	private double level = -1.0;                                      // the ground it reckons it must clear
	private int clearT;
	/** The trapdoor's middle, behind the gondola's middle (blocks). */
	private static final double HATCH_BACK = 2.0 / 16.0;
	private Entity target;
	private MobBungee bungee;
	private int retarget, bungeeCd = 60, wanderT;
	private double wanderX, wanderZ;
	private boolean lifted, persistentSpawn;

	public MobBlimp(World world) {
		super(world);
		this.setSize(3.0F, 5.4F);
		this.setHealthRaw(this.getMaxHealth());
	}

	@Override
	protected void defineSynchedData() {
		super.defineSynchedData();
		this.entityData.define(DATA_HATCH, (byte) 0, Byte.class);
		this.entityData.define(DATA_JUMPER, (byte) SEATED, Byte.class);
		this.entityData.define(DATA_CRASH, (byte) 0, Byte.class);
		this.entityData.define(DATA_OWNED, (byte) 0, Byte.class);
		this.entityData.define(DATA_CHEST, (byte) 0, Byte.class);
	}

	// ------------------------------------------------------------------ yours: hatched from a wool egg, flown by you
	/** Synced: a blimp of your own (wool balloon, no crew, no cult): it hunts nothing and goes where you steer it. */
	private static final int DATA_OWNED = 19;
	/** Where you sit (the pilot's seat): blocks forward of its middle, and the seat's height for a rider's feet. */
	private static final double SEAT_FWD = 0.65, SEAT_Y = 0.4375;     // (yours is drawn 2 pixels up, its keel on the ground)     // a little nearer the wheel than his seat, to reach it
	/** Its top speed under you (blocks a tick), and how fast it climbs and comes down. */
	private static final double OWN_V = 0.3, OWN_CLIMB = 0.12;
	private int inFwd; private boolean inUp; private float riderYaw, riderPitch;

	public boolean owned() { return this.entityData.getByte(DATA_OWNED) != 0; }

	/** How far its engine is running (1) or wound down (0): yours stops it on the ground. */
	public float engine = 1.0F;

	/** Yours, down on the ground and nobody climbing: parked - it doesn't turn or drive, it sits. */
	public boolean parked() { return this.onGround && !(inUp && this.passenger instanceof Player); }

	public void setOwned() {
		this.entityData.set(DATA_OWNED, (byte) 1);
		hasJumper = false; lifted = true; persistentSpawn = true;
		this.entityData.set(DATA_JUMPER, (byte) GONE);
	}

	// ------------------------------------------------------------------ the chest at the back, where the jumper's bench was
	/** Synced: no chest (0), a chest (1), or a chest with someone looking into it, its lid up (2). */
	private static final int DATA_CHEST = 20;
	/** What's in it (server side). */
	public final BlimpChest chest = new BlimpChest(this);
	/** The chest that was put in it, given back when the blimp's lost. */
	private ItemStack chestItem;
	/** Client side: how far up its lid is. */
	public float lid, lidO;
	/** Where it is, around the blimp's middle (blocks): behind it, either side, and up from its keel. */
	private static final double CHEST_BACK0 = 0.45, CHEST_BACK1 = 1.55, CHEST_SIDE = 0.6, CHEST_Y0 = 0.2, CHEST_Y1 = 1.45;

	public boolean hasChest() { return this.entityData.getByte(DATA_CHEST) != 0; }
	public boolean chestOpen() { return this.entityData.getByte(DATA_CHEST) == 2; }

	private static boolean isChest(ItemStack s) {
		if (s == null) return false;
		int id = s.itemID;
		return id == Blocks.CHEST_PLANKS_OAK.id() || id == Blocks.CHEST_PLANKS_OAK_PAINTED.id()
			|| id == Blocks.CHEST_LEGACY.id() || id == Blocks.CHEST_LEGACY_PAINTED.id();
	}

	/** Is this one (you, aboard) looking at the chest? A ray from your eyes against its box, turned with the blimp. */
	public boolean lookingAtChest(Entity p) {
		if (p == null) return false;
		double yaw = Math.toRadians(this.yRot), fx = -Math.sin(yaw), fz = Math.cos(yaw);   // its bow, and its right
		double ly = Math.toRadians(p.yRot), lp = Math.toRadians(p.xRot);
		double dx = -Math.sin(ly) * Math.cos(lp), dy = -Math.sin(lp), dz = Math.cos(ly) * Math.cos(lp);
		double ex = p.x - this.x, ey = p.y + p.getHeadHeight() - this.y, ez = p.z - this.z;
		// into its own frame: back (astern), side, up
		double o0 = -(ex * fx + ez * fz), o1 = ex * fz - ez * fx, o2 = ey;
		double d0 = -(dx * fx + dz * fz), d1 = dx * fz - dz * fx, d2 = dy;
		double[] o = {o0, o1, o2}, d = {d0, d1, d2}, lo = {CHEST_BACK0, -CHEST_SIDE, CHEST_Y0}, hi = {CHEST_BACK1, CHEST_SIDE, CHEST_Y1};
		double t0 = 0.0, t1 = 4.0;
		for (int k = 0; k < 3; k++) {
			if (Math.abs(d[k]) < 1e-9) { if (o[k] < lo[k] || o[k] > hi[k]) return false; continue; }
			double a = (lo[k] - o[k]) / d[k], b = (hi[k] - o[k]) / d[k];
			if (a > b) { double q = a; a = b; b = q; }
			t0 = Math.max(t0, a); t1 = Math.min(t1, b);
			if (t0 > t1) return false;
		}
		return true;
	}

	/**
	 * Aboard yours, your clicks go past it to the world (to dig, build, fight from the gondola), except when you're
	 * looking back at the chest: then they're on the blimp, to open it (or, with a chest in your hand, to put one in).
	 */
	@Override
	public boolean passesThroughRiderTargeting(ItemStack held) {
		if (!owned()) return super.passesThroughRiderTargeting(held);
		return !lookingAtChest(this.passenger);
	}

	/**
	 * Right-click it to climb aboard; sneak to get off. With a chest in your hand, right-click it to put the chest in
	 * at the back, where the bench was; then, aboard, look back at it and right-click to open it - or from the
	 * ground, sneak and right-click.
	 */
	@Override
	public boolean interact(Player player) {
		if (!owned()) return super.interact(player);
		ItemStack held = player.inventory.getCurrentItem();
		if (!hasChest() && isChest(held) && (this.passenger == null || this.passenger == player)) {
			if (!this.world.isClientSide) {
				chestItem = new ItemStack(held.itemID, 1, held.getMetadata());
				this.entityData.set(DATA_CHEST, (byte) 1);
				held.consumeItem(player);
				if (held.stackSize <= 0) player.inventory.setItem(player.inventory.getCurrentSlot(), null);
				this.world.playSoundAtEntity(null, this, "random.door_close", 1.0F, 0.8F);
			}
			return true;
		}
		if (hasChest() && (this.passenger == player || player.isSneaking())) {
			if (!this.world.isClientSide) player.displayChestScreen(chest, this.x, this.y, this.z);
			return true;
		}
		if (this.passenger != null && this.passenger != player) return true;
		if (!this.world.isClientSide && this.passenger == null) player.startRiding(this);
		return true;
	}

	/**
	 * You in the pilot's seat at the wheel. And your keys: whatever you pressed shows as your motion this tick (the
	 * game moves a rider by its keys, then asks its vehicle where to put it), so read it here, before it's zeroed.
	 */
	@Override
	public void positionRider() {
		Entity p = this.passenger;
		if (p == null) return;
		if (!owned()) { super.positionRider(); return; }
		if (p instanceof Player) {
			double ly = Math.toRadians(p.yRot), f = p.xd * -Math.sin(ly) + p.zd * Math.cos(ly);
			inFwd = f > 0.002 ? 1 : f < -0.002 ? -1 : 0;
			inUp = ((Player) p).isJumping();
			riderYaw = p.yRot; riderPitch = p.xRot;
		}
		placeRider();
	}

	/**
	 * In the seat, exactly: where it is now, and (so the game, drawing everything between last tick and this, draws you
	 * moving with it) where the seat was last tick, from where it was then and the way it faced then. Done again at
	 * the end of its own move each tick, so whichever of you the world moves first, you never trail it.
	 */
	private void placeRider() {
		Entity p = this.passenger;
		if (p == null) return;
		double yaw = Math.toRadians(this.yRot), yawO = Math.toRadians(this.yRotO), h = SEAT_Y + p.getRidingHeight();
		p.setPos(this.x - Math.sin(yaw) * SEAT_FWD, this.y + h, this.z + Math.cos(yaw) * SEAT_FWD);
		p.xo = this.xo - Math.sin(yawO) * SEAT_FWD; p.yo = this.yo + h; p.zo = this.zo + Math.cos(yawO) * SEAT_FWD;
		p.xd = p.yd = p.zd = 0;
		p.fallDistance = 0;
		if (p instanceof Mob) { Mob m = (Mob) p; m.yBodyRot = this.yRot; m.yBodyRotO = this.yRotO; }   // sat facing the wheel
	}

	/** It turns to where you look, so it mustn't turn your look with it (or it would chase it round forever). */
	@Override public float getYRotDelta() { return owned() ? 0.0F : super.getYRotDelta(); }
	@Override public float getXRotDelta() { return owned() ? 0.0F : super.getXRotDelta(); }

	/**
	 * Flying it: it swings round to where you look; forward to drive it on (it speeds up and slows like a ship, with
	 * the same momentum), back to brake and creep astern; jump to climb; and going forward, look down to bring it down
	 * and up to climb; standing still, look straight down to come straight down. Nobody aboard, it slows and holds its
	 * height. Down on the ground it's parked (see parked()): jump to take off.
	 */
	private void pilotBy() {
		this.yBodyRot = this.yRot;
		if (parked()) {                                                   // sat on its keel: it stays put, and stays down
			this.xd *= 0.3; this.zd *= 0.3;
			this.yd = -0.04;                                              // (pressed to the ground, so it knows it's on it)
			return;
		}
		double yaw = Math.toRadians(this.yRot), fx = -Math.sin(yaw), fz = Math.cos(yaw);
		double fwd = this.xd * fx + this.zd * fz, side = this.xd * fz - this.zd * fx;
		double wantV = 0, wantY = 0;
		if (this.passenger instanceof Player) {
			float diff = MathHelper.wrapDegrees(riderYaw - this.yRot);
			if (inFwd != 0 || Math.abs(fwd) > 0.03) {
				float turn = 2.4F + 2.0F * (float) Math.max(0.0, 1.0 - Math.abs(fwd) / 0.2);
				this.yRot += Math.max(-turn, Math.min(turn, diff));
			}
			wantV = inFwd > 0 ? OWN_V * Math.max(0.25, Math.cos(Math.toRadians(diff))) : inFwd < 0 ? -0.06 : 0.0;
			if (inUp) wantY = OWN_CLIMB;
			else if (inFwd == 0 && riderPitch > 50.0F) wantY = -OWN_CLIMB * 0.7;    // looking straight down, not going anywhere: down it comes
			else if (inFwd > 0 && Math.abs(riderPitch) > 12.0F) wantY = Math.max(-OWN_CLIMB, Math.min(OWN_CLIMB, -(riderPitch - Math.signum(riderPitch) * 12.0F) / 40.0F * OWN_CLIMB));
		}
		this.yBodyRot = this.yRot;
		double a = fwd * 0.099 + (wantV - fwd) * 0.12;
		a = Math.max(-0.024, Math.min(0.03, a));
		this.xd += fx * a - fz * side * 0.32; this.zd += fz * a + fx * side * 0.32;
		if (sinking()) { wantY = Math.min(wantY, -0.03); this.xd *= 0.97; this.zd *= 0.97; }   // holed: it won't stay up
		this.yd += (wantY - this.yd) * 0.15 + this.yd * 0.02;
	}


	public int jumper() { return this.entityData.getByte(DATA_JUMPER); }

	/** Shot down: falling out of the sky, past saving. */
	public boolean crashing() { return this.entityData.getByte(DATA_CRASH) != 0; }

	public boolean hatchOpen() { return this.entityData.getByte(DATA_HATCH) != 0; }

	@Override public int getMaxHealth() { return 44; }
	@Override public int getMaxSpawnedInChunk() { return 1; }
	@Override public String getLivingSound() { return null; }   // its sounds are its own: see sounds()
	@Override protected String getHurtSound() { return "btavillagers:body_thud"; }
	@Override protected String getDeathSound() { return "btavillagers:cultist_death"; }
	@Override protected float getSoundVolume() { return 2.0F; }
	@Override public void knockBack(Entity attacker, int damage, double dx, double dz) {}
	@Override public boolean isPushable() { return false; }

	public void setPersistent() { persistentSpawn = true; }
	@Override protected boolean canDespawn() { return !persistentSpawn && bungee == null && !owned(); }
	public boolean sinking() { return this.getHealth() <= this.getMaxHealth() / 3 || crashing(); }

	/** At night, now and then, under open sky, and never two in the same stretch of sky. */
	@Override
	public boolean canSpawnHere() {
		if (this.random.nextInt(8) != 0 || this.world.isDaytime()) return false;
		int x = MathHelper.floor(this.x), y = MathHelper.floor(this.y), z = MathHelper.floor(this.z);
		if (!this.world.canBlockSeeTheSky(x, y, z)) return false;
		AABBd box = new AABBd(this.x - 100, 0, this.z - 100, this.x + 100, 256, this.z + 100);
		if (!this.world.getEntitiesWithinAABB(MobBlimp.class, box).isEmpty()) return false;
		return super.canSpawnHere();
	}

	/** The killing blow. The balloon goes, and it all comes down together, turning over, smoking. */
	private void startCrash() {
		if (crashing()) return;
		this.entityData.set(DATA_CRASH, (byte) 1);
		if (bungee != null) { bungee.cut(true); bungee = null; }        // the jumper goes down with it
		crashT = 0; spin = (this.random.nextBoolean() ? 1.0F : -1.0F) * (2.5F + this.random.nextFloat() * 2.0F);
		this.world.playSoundAtEntity(null, this, "btavillagers:body_thud", 3.0F, 0.45F);
		this.world.playSoundAtEntity(null, this, "random.fizz", 3.0F, 0.5F);           // the air going out of it
		for (int i = 0; i < 20; i++)
			this.world.spawnParticle(i % 4 == 0 ? "explode" : "largesmoke", this.x + (this.random.nextDouble() - 0.5) * 4.0, this.y + 3.0 + this.random.nextDouble() * 3.0,
				this.z + (this.random.nextDouble() - 0.5) * 4.0, 0, 0.1, 0, 0, false);
	}

	/** Falling: faster and faster, turning slowly, trailing smoke, until it hits something. */
	private void fall() {
		crashT++;
		this.yd = Math.max(-1.1, this.yd - 0.06);
		this.xd *= 0.97; this.zd *= 0.97;
		this.yRot += spin; this.yBodyRot = this.yRot;
		if (crashT % 2 == 0) this.world.spawnParticle(crashT % 6 == 0 ? "flame" : "largesmoke", this.x + (this.random.nextDouble() - 0.5) * 2.0, this.y + 3.0,
			this.z + (this.random.nextDouble() - 0.5) * 2.0, 0, 0.08, 0, 0, false);
		if (crashT > 3 && (this.onGround || this.horizontalCollision || this.isInWater() || this.y - groundBelow() < 0.6 || crashT > 600)) crash();
	}

	/**
	 * It hits. Whatever it lands on is hurt; the gondola is smashed on the ground with its bow up and the propeller
	 * stuck in the earth, the balloon's hides and net strewn off to one side, its red tail among them, and the
	 * lanterns break and start a fire. The crew climb out of it, hurt, and fight. Nothing is built over anything
	 * that was there, and a crash into water leaves nothing but the crew, swimming.
	 */
	private void crash() {
		boolean water = this.isInWater();
		this.world.playSoundAtEntity(null, this, "random.explode", 2.5F, 0.6F);
		this.world.playSoundAtEntity(null, this, "btavillagers:body_thud", 3.0F, 0.4F);
		for (int i = 0; i < 40; i++)
			this.world.spawnParticle(i % 3 == 0 ? "explode" : "largesmoke", this.x + (this.random.nextDouble() - 0.5) * 6.0, this.y + this.random.nextDouble() * 3.0,
				this.z + (this.random.nextDouble() - 0.5) * 6.0, 0, 0.12, 0, 0, false);
		AABBd under = new AABBd(this.x - 2.5, this.y - 1.0, this.z - 2.5, this.x + 2.5, this.y + 3.0, this.z + 2.5);
		for (Entity e : this.world.getEntitiesWithinAABBExcludingEntity(this, under))
			if (e instanceof Mob && !(e instanceof MobCultist)) e.hurt(this, 8, DamageType.BLAST);
		if (this.passenger != null) this.ejectRider();                    // thrown clear as it hits
		if (!water) wreck();
		if (!owned()) crew(water);
		this.remove();
		dropDeathItems();
	}

	private void wreck() {
		double yaw = Math.toRadians(this.yRot), fx = -Math.sin(yaw), fz = Math.cos(yaw), sx = fz, sz = -fx;
		int side = this.random.nextBoolean() ? 1 : -1;                       // which way the balloon went over
		int planks = net.minecraft.core.block.Blocks.PLANKS_OAK.id(), slab = net.minecraft.core.block.Blocks.SLAB_PLANKS_OAK.id();
		int fence = net.minecraft.core.block.Blocks.FENCE_PLANKS_OAK.id(), wool = net.minecraft.core.block.Blocks.WOOL.id();
		int web = net.minecraft.core.block.Blocks.COBWEB.id(), fire = net.minecraft.core.block.Blocks.FIRE.id();
		for (int a = -2; a <= 2; a++) for (int b = 0; b <= 1; b++)               // the gondola, smashed, its floor in pieces
			if (this.random.nextInt(4) != 0) put(fx, fz, sx, sz, a, b * side, 0, (a + b) % 2 == 0 ? planks : slab, 0);
		put(fx, fz, sx, sz, 3, 0, 0, planks, 0); put(fx, fz, sx, sz, 3, 0, 1, fence, 0);   // the bow, stood up out of it
		put(fx, fz, sx, sz, -3, 0, 0, fence, 0); put(fx, fz, sx, sz, -3, 0, 1, fence, 0);  // the propeller in the earth
		for (int a = -5; a <= 4; a++) for (int b = 2; b <= 5; b++) {             // the balloon, gone over to the side
			int r = this.random.nextInt(10);
			if (r < 3) put(fx, fz, sx, sz, a, b * side, 0, wool, owned() ? 0 : 12);   // the brown of its hides, torn (yours: white wool)
			else if (r == 4 && a <= -3 && !owned()) put(fx, fz, sx, sz, a, b * side, 0, wool, 14);   // the red of its tail
			else if (r == 5 && this.random.nextInt(3) == 0) put(fx, fz, sx, sz, a, b * side, 0, web, 0);   // the rope net, tangled
		}
		for (int b = -1; b <= 1; b += 2)                                       // the lanterns: smashed, alight
			if (this.random.nextInt(10) < 7) put(fx, fz, sx, sz, 4, b, 0, fire, 0);
	}

	/** One block of the wreck at (along, across) the way it faced, on the ground there (+up), if there's room. */
	private void put(double fx, double fz, double sx, double sz, int a, int b, int up, int id, int meta) {
		int x = MathHelper.floor(this.x + fx * a + sx * b), z = MathHelper.floor(this.z + fz * a + sz * b);
		int y = this.world.getHeightValue(x, z) + up;
		if (y < 1 || y > 250) return;
		int below = this.world.getBlockId(x, y - 1, z);
		net.minecraft.core.block.Block<?> bb = net.minecraft.core.block.Blocks.getBlock(below);
		if (up == 0 && (bb == null || !bb.getMaterial().isSolid() || bb.getMaterial().isLiquid())) return;
		int here = this.world.getBlockId(x, y, z);
		net.minecraft.core.block.Block<?> hb = net.minecraft.core.block.Blocks.getBlock(here);
		if (here != 0 && (hb == null || !hb.getMaterial().isReplaceable())) return;
		this.world.setBlockAndMetadataWithNotify(x, y, z, id, meta);
	}

	/** The crew: thrown out with the wreck, and dead where they land - the pilot, and the jumper if he was aboard. */
	private void crew(boolean water) {
		int n = hasJumper && bungee == null ? 2 : 1;
		for (int i = 0; i < n; i++) {
			MobCultist c = new MobCultist(this.world);
			c.setRank(MobCultist.ACOLYTE);
			double a = this.random.nextDouble() * Math.PI * 2.0;
			double cx = this.x + Math.cos(a) * 2.0, cz = this.z + Math.sin(a) * 2.0;
			int gx = MathHelper.floor(cx), gz = MathHelper.floor(cz), gy = this.world.getHeightValue(gx, gz);
			c.setPos(cx, water ? this.y : gy + 0.5, cz);
			this.world.entityJoinedWorld(c);
			c.hurt(null, 1000, DamageType.FALL);                                   // nobody walks away from it
			try {                                                                  // and a stain where he hit (never worth losing the rest over)
				if (!water && Flaying.bloodSplat != null && this.world.isAirBlock(gx, gy, gz)
					&& this.world.isBlockNormalCube(new net.minecraft.core.world.pos.TilePos(gx, gy - 1, gz)))
					this.world.setBlockWithNotify(gx, gy, gz, Flaying.bloodSplat.id());
			} catch (RuntimeException ignored) {}
		}
	}

	private double groundBelow() {
		return this.world.getHeightValue(MathHelper.floor(this.x), MathHelper.floor(this.z));
	}

	@Override
	public void tick() {
		super.tick();
		if (owned()) placeRider();                                       // after its move: see placeRider
		hatchO = hatch;                                                   // the trapdoor swings: open fast, shut a little slower
		hatch = hatchOpen() ? Math.min(1.0F, hatch + 0.2F) : Math.max(0.0F, hatch - 0.14F);
		int j = jumper();
		if (lastJumper == GONE && j != GONE) up = 1.0F;                  // back aboard, stood at the hatch: he goes and sits down
		lastJumper = j;
		upO = up;
		up = j == SEATED ? Math.max(0.0F, up - 0.07F) : Math.min(1.0F, up + 0.09F);
		// how it carries itself: lean into turns, the gondola swinging back as it speeds up and forward as it brakes
		double yaw = Math.toRadians(this.yRot);
		double fwd = (this.x - this.xo) * -Math.sin(yaw) + (this.z - this.zo) * Math.cos(yaw);
		float turnRate = MathHelper.wrapDegrees(this.yRot - this.yRotO);
		float accel = (float) (fwd - lastFwd); lastFwd = fwd;
		bankO = bank; bank += (Math.max(-0.32F, Math.min(0.32F, turnRate * 0.1F)) - bank) * 0.12F;
		swingO = swing; swing += (Math.max(-0.28F, Math.min(0.28F, accel * 22.0F)) - swing) * 0.1F;
		climbO = climb; climb += (Math.max(-0.4F, Math.min(0.4F, (float) (this.y - this.yo) * 8.0F)) - climb) * 0.1F;
		// yours, sat on the ground: the engine winds down and the propeller stops, its blades level (off the ground);
		// jump and it starts up again
		engine += ((owned() && parked() ? 0.0F : 1.0F) - engine) * 0.06F;
		propO = prop;
		if (engine > 0.08F) prop += (accel < -0.004F ? -1.0F : 1.0F) * (0.22F + (float) Math.abs(fwd) * 3.0F) * (sinking() ? 0.4F : 1.0F) * engine;
		else prop += ((float) (Math.floor(prop / Math.PI) * Math.PI + Math.PI / 2.0) - prop) * 0.15F;
		crashO = crash; crash = crashing() ? Math.min(1.0F, crash + 0.04F) : 0.0F;
		lidO = lid; lid = chestOpen() ? Math.min(1.0F, lid + 0.12F) : Math.max(0.0F, lid - 0.12F);
		if (!this.world.isClientSide && hasChest()) {                      // the lid up while someone's looking in
			boolean open = this.tickCount - chest.lastLooked < 3;
			if (open != chestOpen()) {
				this.entityData.set(DATA_CHEST, (byte) (open ? 2 : 1));
				this.world.playSoundAtEntity(null, this, open ? "random.door_open" : "random.door_close", 0.8F, 0.85F + this.random.nextFloat() * 0.1F);
			}
		}
		if (this.world.isClientSide) return;
		if (crashing()) { fall(); return; }
		if (owned()) {                                                   // yours: no crew, no hatch, no hunting
			sounds();
			if (sinking() && this.tickCount % 3 == 0)
				this.world.spawnParticle("largesmoke", this.x + (this.random.nextDouble() - 0.5) * 2.0, this.y + 4.0, this.z + (this.random.nextDouble() - 0.5) * 2.0, 0, 0.05, 0, 0, false);
			return;
		}
		if (sinking() && !fled) {                                          // holed: it turns for home, limping
			fled = true; if (bungee != null) bungee.cut(true);                 // the rope goes, and him with it
			startRetreat(); returning = false;
		}
		int want = !hasJumper ? GONE : bungee == null ? SEATED
			: bungee.state() == MobBungee.MARK && bungee.stateTime() < MobBungee.MARK_TIME - 30 ? SEATED
			: bungee.showing() ? GONE : STANDING;
		if (want != j) this.entityData.set(DATA_JUMPER, (byte) want);
		sounds();
		boolean open = bungee != null && (bungee.state() != MobBungee.MARK || bungee.stateTime() >= MobBungee.MARK_TIME - 16);
		if (open != hatchOpen()) {
			this.entityData.set(DATA_HATCH, (byte) (open ? 1 : 0));
			this.world.playSoundAtEntity(null, this, open ? "random.door_open" : "random.door_close", 1.4F, 0.6F);
		}
		if (!lifted) {                                                   // spawned on the ground: up to where it flies
			lifted = true;
			if (this.y < groundBelow() + CRUISE - 2) this.setPos(this.x, Math.min(240.0, groundBelow() + CRUISE), this.z);
		}
		if (sinking() && this.tickCount % 3 == 0)
			this.world.spawnParticle("largesmoke", this.x + (this.random.nextDouble() - 0.5) * 2.0, this.y + 4.0, this.z + (this.random.nextDouble() - 0.5) * 2.0, 0, 0.05, 0, 0, false);
		if (bungee != null && (!bungee.isAlive() || bungee.removed)) bungeeDone(bungee, LOST);
	}

	@Override
	protected void updateAI() {
		if (crashing()) return;                                            // nobody's flying it now: see fall()
		if (owned()) { pilotBy(); return; }
		this.tryToDespawn();
		if (bungeeCd > 0) bungeeCd--;
		if (comeBack > 0) comeBack--;
		modeT++;
		if (bungee != null) { mode = HOLD; hold(); return; }
		if (this.world.isDaytime() && !persistentSpawn && mode != LEAVE) setMode(LEAVE);
		if (--retarget <= 0 && mode != LEAVE && mode != RETREAT) { retarget = 20; pickTarget(); }
		double ground = updateLevel();
		switch (mode) {
			case PATROL: {
				if (target != null && hasJumper && comeBack <= 0 && !sinking()) {       // a look round first, or (one time in three) straight in
					if (this.random.nextInt(3) == 0) { setMode(APPROACH); feint = false; } else startCircle(0.25 + this.random.nextDouble() * 0.35);
					break;
				}
				if (returning) {                                              // back to where it last hunted, and look about there
					returning = false; wanderT = 400;
					wanderX = huntX + (this.random.nextDouble() - 0.5) * 12.0; wanderZ = huntZ + (this.random.nextDouble() - 0.5) * 12.0;
				}
				if (--wanderT <= 0 || Math.abs(wanderX - this.x) + Math.abs(wanderZ - this.z) < 6) {
					wanderT = 300 + this.random.nextInt(200);
					wanderX = this.x + (this.random.nextDouble() - 0.5) * 90.0;
					wanderZ = this.z + (this.random.nextDouble() - 0.5) * 90.0;
				}
				fly(wanderX, wanderZ, ground + CRUISE, PATROL_V, false);
				break;
			}
			case CIRCLE: {                                                    // part way round you, getting a look
				if (target == null) { setMode(PATROL); break; }
				double ang = Math.atan2(this.z - target.z, this.x - target.x);
				if (modeT > 1) circled += Math.abs(MathHelper.wrapDegrees((float) Math.toDegrees(ang - lastAng)));
				lastAng = ang;
				double lead = ang + circleDir * 0.6, r = 11.0;
				fly(target.x + Math.cos(lead) * r, target.z + Math.sin(lead) * r, Math.max(ground + CRUISE - 6.0, target.y + 16.0), CIRCLE_V, false);
				if (circled >= circleLaps * 360.0) { feint = this.random.nextInt(5) == 0; setMode(APPROACH); }
				break;
			}
			case APPROACH: {
				if (target == null) { setMode(PATROL); break; }
				double ty = Math.max(ground + 10.0, target.y + 14.0);
				if (feint) {                                                  // straight over, not stopping, and round again
					double yaw = Math.toRadians(this.yRot), fx = -Math.sin(yaw), fz = Math.cos(yaw);
					fly(target.x + fx * 16.0, target.z + fz * 16.0, ty, APPROACH_V * 1.05, false);
					if ((this.x - target.x) * fx + (this.z - target.z) * fz > 8.0 || modeT > 200) startCircle(0.2 + this.random.nextDouble() * 0.25);
					break;
				}
				double yaw = Math.toRadians(this.yRot);                        // bring the hatch, not the middle, over them
				double ax = target.x - HATCH_BACK * Math.sin(yaw), az = target.z + HATCH_BACK * Math.cos(yaw);
				double d = fly(ax, az, ty, APPROACH_V, true);
				double v = Math.sqrt(this.xd * this.xd + this.zd * this.zd);
				if (d < 1.8 && v < 0.07 && bungeeCd <= 0) dropBungee();
				else if (modeT > 300) startCircle(0.3);
				break;
			}
			case RETREAT: {                                                   // off a way, idling, then back to hunting
				double d = fly(awayX, awayZ, ground + CRUISE + 4.0, d0() > 12 ? RETREAT_V : PATROL_V, true);
				if (d < 6.0 && comeBack <= 0) setMode(PATROL);
				break;
			}
			case LEAVE: {                                                     // dawn: up and away
				double yaw = Math.toRadians(this.yRot);
				fly(this.x - Math.sin(yaw) * 30.0, this.z + Math.cos(yaw) * 30.0, ground + 46.0, LEAVE_V, false);
				break;
			}
		}
	}

	private double d0() { return Math.sqrt((awayX - this.x) * (awayX - this.x) + (awayZ - this.z) * (awayZ - this.z)); }

	private void setMode(int m) { mode = m; modeT = 0; }

	private void startCircle(double laps) {
		setMode(CIRCLE); circled = 0; circleLaps = laps; feint = false;
		circleDir = this.random.nextBoolean() ? 1 : -1;
		if (target != null) lastAng = Math.atan2(this.z - target.z, this.x - target.x);
	}

	/** Pull off somewhere out of the way, and don't come hunting again for a while. */
	private void startRetreat() {
		double from = target != null ? Math.atan2(this.z - target.z, this.x - target.x) : this.random.nextDouble() * Math.PI * 2.0;
		double a = from + (this.random.nextDouble() - 0.5) * 2.0, dist = 34.0 + this.random.nextDouble() * 14.0;
		double ox = target != null ? target.x : this.x, oz = target != null ? target.z : this.z;
		awayX = ox + Math.cos(a) * dist; awayZ = oz + Math.sin(a) * dist;
		huntX = ox; huntZ = oz; returning = hasJumper;                       // it'll be back here after
		comeBack = 300 + this.random.nextInt(320);
		target = null; misses = 0; blocked = 0;
		setMode(RETREAT);
	}

	/** Over the drop: still, the hatch held right over the mark. */
	private void hold() {
		double yaw = Math.toRadians(this.yRot);
		double hx = bungee.x - HATCH_BACK * Math.sin(yaw) - this.x, hz = bungee.z + HATCH_BACK * Math.cos(yaw) - this.z;
		this.xd = Math.max(-0.12, Math.min(0.12, hx * 0.1)); this.zd = Math.max(-0.12, Math.min(0.12, hz * 0.1));
		this.yd *= 0.8;
		this.yBodyRot = this.yRot;
	}

	/**
	 * Steer like a ship: turn toward (tx, tz), and drive the way it faces - harder the straighter it's pointed, easing off
	 * (if arrive) as it nears, reversing to brake when going too fast - with the sideways drift damped out. Height
	 * follows ty gently. Returns the distance left.
	 */
	private double fly(double tx, double tz, double ty, double speed, boolean arrive) {
		double dx = tx - this.x, dz = tz - this.z, dh = Math.sqrt(dx * dx + dz * dz);
		double yaw = Math.toRadians(this.yRot), fx = -Math.sin(yaw), fz = Math.cos(yaw);
		double fwd = this.xd * fx + this.zd * fz, side = this.xd * fz - this.zd * fx;
		float diff = 0.0F;
		if (dh > 0.5) {
			float want = (float) (Math.atan2(dz, dx) * 180.0 / Math.PI) - 90.0F;
			diff = MathHelper.wrapDegrees(want - this.yRot);
			float turn = 3.6F + 3.0F * (float) Math.max(0.0, 1.0 - Math.abs(fwd) / 0.2);   // tighter when slow
			this.yRot += Math.max(-turn, Math.min(turn, diff));
		}
		this.yBodyRot = this.yRot;
		double wantV = (arrive ? Math.min(speed, dh * 0.045) : speed) * Math.max(0.0, Math.cos(Math.toRadians(diff)));
		double a = fwd * 0.099 + (wantV - fwd) * 0.22;                     // hold the drag off, and steer the speed to wantV
		a = Math.max(-0.028, Math.min(0.034, a));
		this.xd += fx * a - fz * side * 0.32; this.zd += fz * a + fx * side * 0.32;   // and no skating sideways
		// height: no spring, no bobbing - it wants a climb rate in proportion to how far off it is, slow either way
		// (a steady climb, a slower sink), and eases its rate toward that. Close over the ground, it climbs harder
		double ty2 = Math.min(240.0, ty), close = this.y - groundBelow();
		double wantY = Math.max(close < 8.0 ? -0.0 : -0.05, Math.min(close < 8.0 ? 0.14 : 0.09, (ty2 - this.y) * 0.035));
		this.yd += (wantY - this.yd) * 0.12 + this.yd * 0.02;               // (and a little to cover the air's drag on it)
		if (sinking()) {                                                      // losing height, smoking - but it
			this.yd = Math.min(this.yd, -0.03);                                // fights to stay off the ground
			if (close < 3.5) this.yd = Math.max(this.yd, 0.01);
			this.xd *= 0.97; this.zd *= 0.97;
		}
		return dh;
	}

	/**
	 * What you hear of it: the propeller's whup, one seamless loop played end to end, pitched up the faster it goes and
	 * down as it sinks; heard from about 60 blocks off, before you see it. Each copy is started as the last one's loop
	 * runs out (kept to the fraction of a tick, so it doesn't drift), so the beat neither doubles nor dips.
	 */
	private void sounds() {
		if (owned() && engine < 0.3F) { propLeft = 0; return; }           // engine off
		float speed = (float) Math.abs(lastFwd);
		float want = (sinking() ? 0.6F : 0.78F) + Math.min(speed, 0.3F) * 2.0F;
		propPitch = propPitch == 0 ? want : propPitch + (want - propPitch) * 0.05F;  // eases, so the beat speeds up and slows down
		propLeft = Math.max(propLeft - 1, -5);
		if (propLeft > 0) return;
		if (sinking() && this.random.nextInt(3) == 0) { propLeft += 10 + this.random.nextInt(20); return; }   // missing, coughing
		this.world.playSoundAtEntity(null, this, "btavillagers:blimp_prop", 3.8F, propPitch);
		propLeft += PROP_LOOP / propPitch;      // the next copy starts as this one's loop ends: they overlap only in the tail
	}

	/** blimp_prop's loop, in ticks at pitch 1 (tools/blimp_sound.py: LOOP = 2.0 s, ten beats, then a 0.12 s tail). */
	private static final float PROP_LOOP = 40.0F;

	/**
	 * The height it must clear, its flight level: the highest ground (trees and all) in a broad swathe around it and
	 * a long way ahead. It goes up at once when something higher comes into that swathe, but only comes down once the
	 * ground has stayed lower for a good while, and slowly - so it holds its height over rolling country and over
	 * the dips between hills instead of riding every bump, and starts climbing well before a hill, not at it.
	 */
	private double updateLevel() {
		double yaw = Math.toRadians(this.yRot), fx = -Math.sin(yaw), fz = Math.cos(yaw), g = 0;
		for (int k = -8; k <= 40; k += 8)
			for (int l = -12; l <= 12; l += 12)
				g = Math.max(g, this.world.getHeightValue(MathHelper.floor(this.x + fx * k + fz * l), MathHelper.floor(this.z + fz * k - fx * l)));
		if (level < 0.0 || g >= level) { level = g; clearT = 0; }
		else if (++clearT > 100) level = Math.max(g, level - 0.03);
		return level;
	}


	/** You, if you're near and it can see you; else a villager; else nobody. */
	private void pickTarget() {
		if (target != null && (!target.isAlive() || target.removed || horiz(target) > 64.0)) target = null;
		Player p = this.world.getClosestPlayerToEntity(this, 56.0);
		if (p != null && p.isAlive() && p.getGamemode().hasHostileMobs() && horiz(p) < 48.0) { target = p; return; }
		if (target instanceof Player) target = null;
		if (target != null) return;
		AABBd box = new AABBd(this.x - 40, this.y - 40, this.z - 40, this.x + 40, this.y + 8, this.z + 40);
		double best = Double.MAX_VALUE;
		for (MobVillager v : this.world.getEntitiesWithinAABB(MobVillager.class, box)) {
			if (!v.isAlive() || v instanceof MobCultist || v.vehicle != null) continue;
			double d = horiz(v);
			if (d < best) { best = d; target = v; }
		}
	}

	private double horiz(Entity e) { double dx = e.x - this.x, dz = e.z - this.z; return Math.sqrt(dx * dx + dz * dz); }

	/** Whether there's open air all the way down from the gondola to above its head: a roof keeps it off you. */
	private boolean clearDown(Entity t) {
		int x = MathHelper.floor(t.x), z = MathHelper.floor(t.z);
		for (int y = MathHelper.floor(t.bb.maxY) + 1; y < MathHelper.floor(this.y); y++)
			if (!this.world.isAirBlock(x, y, z)) return false;
		return true;
	}

	private void dropBungee() {
		if (!hasJumper) { startRetreat(); return; }
		if (!target.onGround || !clearDown(target)) {                       // under a roof, or not on the ground: look again
			bungeeCd = 40;
			if (++blocked >= 3) startRetreat(); else startCircle(0.3 + this.random.nextDouble() * 0.3);
			return;
		}
		double groundY = target.bb.minY;
		MobBungee b = new MobBungee(this.world);
		b.hangFrom(this, target, target.x, target.z, groundY, this.y - 0.1);
		this.world.entityJoinedWorld(b);
		bungee = b; blocked = 0;
		bungeeCd = 40;
		setMode(HOLD);
	}

	/**
	 * The bungee is back aboard, or lost. Missed: as often as not it goes straight back in for another go (twice at
	 * most). Took someone: it pulls away. Lost him: no one left to drop.
	 */
	void bungeeDone(MobBungee b, int result) {
		if (bungee != b) return;
		bungee = null;
		if (result == LOST) { hasJumper = false; startRetreat(); return; }
		if (result == MISSED && ++misses < 2 && target != null && target.isAlive() && this.random.nextInt(4) != 0) {
			bungeeCd = 30; feint = false; setMode(APPROACH);                  // again, at once
			return;
		}
		startRetreat();
	}

	/** It lifts a little as his weight leaves it, and settles again. */
	void lurch(double dy) { this.yd += dy; }

	@Override
	public boolean hurt(Entity attacker, int damage, DamageType type) {
		if (attacker instanceof MobCultist || attacker instanceof MobBlimp) return false;
		if (attacker != null && attacker == this.passenger) return false;   // not by the one flying it
		if (type == DamageType.FIRE) damage *= 2;                          // hides and tar: it burns
		if (type == DamageType.FALL || crashing()) return false;
		if (damage >= this.getHealth()) {                                  // the killing blow: it doesn't die up there,
			super.hurt(attacker, this.getHealth() - 1, type);               // it comes down
			startCrash();
			return true;
		}
		return super.hurt(attacker, damage, type);
	}

	@Override
	public void onDeath(Entity attacker) {
		if (!this.world.isClientSide) {
			if (bungee != null) bungee.cut(true);
			// the balloon bursts; the pilot tumbles out of the gondola, dead
			this.world.playSoundAtEntity(null, this, "btavillagers:body_thud", 2.5F, 0.5F);
			for (int i = 0; i < 24; i++)
				this.world.spawnParticle(i % 3 == 0 ? "explode" : "largesmoke", this.x + (this.random.nextDouble() - 0.5) * 4.0, this.y + 2.5 + this.random.nextDouble() * 3.0,
					this.z + (this.random.nextDouble() - 0.5) * 4.0, 0, 0.1, 0, 0, false);
			MobCultist pilot = owned() ? null : new MobCultist(this.world);
			if (pilot != null) {
			pilot.setRank(MobCultist.ACOLYTE);
			pilot.setPos(this.x, this.y + 0.5, this.z);
			pilot.xd = (this.random.nextDouble() - 0.5) * 0.4; pilot.zd = (this.random.nextDouble() - 0.5) * 0.4;
			this.world.entityJoinedWorld(pilot);
			pilot.hurt(null, 1000, DamageType.FALL);
			}
		}
		super.onDeath(attacker);
	}

	@Override
	protected void dropDeathItems() {
		int x = MathHelper.floor(this.x), y = MathHelper.floor(this.y), z = MathHelper.floor(this.z);
		if (hasChest()) {                                                  // the chest and all that was in it
			chest.spill();
			this.world.dropItem(x, y, z, chestItem != null ? chestItem : new ItemStack(Blocks.CHEST_PLANKS_OAK, 1));
			chestItem = null; this.entityData.set(DATA_CHEST, (byte) 0);
		}
		this.world.dropItem(x, y, z, new ItemStack(Items.LEATHER, 3 + this.random.nextInt(4)));
		this.world.dropItem(x, y, z, new ItemStack(Items.STRING, 2 + this.random.nextInt(4)));
		if (Flaying.villagerSkin != null && this.random.nextInt(2) == 0) this.world.dropItem(x, y, z, new ItemStack(Flaying.villagerSkin, 1 + this.random.nextInt(2)));
		if (Flaying.sphereShard != null && this.random.nextInt(3) == 0) this.world.dropItem(x, y, z, new ItemStack(Flaying.sphereShard, 1));
		ItemStack note = ItemSpheristNote.random(this.random);
		if (note != null) this.world.dropItem(x, y, z, note);
	}

	@Override
	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		tag.putBoolean("BlimpKeep", persistentSpawn);
		tag.putBoolean("BlimpLifted", lifted);
		tag.putBoolean("BlimpJumper", hasJumper);
		tag.putBoolean("BlimpCrash", crashing());
		tag.putBoolean("BlimpFled", fled);
		tag.putBoolean("BlimpOwned", owned());
		tag.putBoolean("BlimpChest", hasChest());
		if (hasChest()) {
			chest.save(tag);
			if (chestItem != null) tag.put("BlimpChestItem", chestItem.writeToNBT(new CompoundTag()));
		}
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		persistentSpawn = tag.getBoolean("BlimpKeep");
		lifted = tag.getBoolean("BlimpLifted");
		hasJumper = !tag.containsKey("BlimpJumper") || tag.getBoolean("BlimpJumper");
		if (tag.getBoolean("BlimpCrash")) { this.entityData.set(DATA_CRASH, (byte) 1); spin = 3.0F; }
		fled = tag.getBoolean("BlimpFled");
		if (tag.getBoolean("BlimpOwned")) setOwned();
		if (tag.getBoolean("BlimpChest")) {
			this.entityData.set(DATA_CHEST, (byte) 1);
			chest.load(tag);
			if (tag.containsKey("BlimpChestItem")) chestItem = ItemStack.readItemStackFromNbt(tag.getCompound("BlimpChestItem"));
		}
	}

	public boolean hasJumper() { return hasJumper; }
	public int mode() { return mode; }
}
