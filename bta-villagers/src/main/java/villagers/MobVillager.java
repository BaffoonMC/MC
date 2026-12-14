package villagers;

import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.entity.MobPathfinder;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import turniplabs.halplibe.helper.network.NetworkHandler;
import net.minecraft.core.world.World;

/**
 * A villager. It wanders, never despawns, and barters: each has a list of offers for its profession (its skin variant).
 * Right-click one to open its trading window.
 */
public class MobVillager extends MobPathfinder {
	/** Client stand-ins only (RendererCorpse): a body taken down off a stake wears this staked skin, face | 8 if through the mouth; -1 otherwise. */
	public int deadSkin = -1;
	public MobVillager(World world) {
		super(world);
		this.setTextureIdentifier(Villagers.MOD_ID, "villager");
		this.setSize(0.6F, 1.95F);
	}

	// ---------- surgery (see Surgery) ----------
	/** Synced: bits 0-1 how it lies (UP, OUT_COLD, STRAPPED); bit 2 Hollow; bit 3 bruised round the eyes. */
	private static final int DATA_SURGERY = 30;                     // (high: MobCultist and the rest under it use 16 up)
	public static final int UP = 0, OUT_COLD = 1, STRAPPED = 2;
	private static final int HOLLOW = 4, BRUISED = 8;
	private static final long WEEK = 24000L * 7;
	private int sedated;                                   // ticks till it wakes
	public int tableX, tableY = -1, tableZ, tableFacing;   // the table it's strapped to
	private long bruisedUntil;
	private boolean blind, waiting;
	private String owner, grudge;                          // who hollowed it out; who it won't deal with

	@Override
	protected void defineSynchedData() {
		super.defineSynchedData();
		this.entityData.define(DATA_SURGERY, (byte) 0, Byte.class);
	}

	private int surgeryBits() { return this.entityData.getByte(DATA_SURGERY); }
	private void setSurgeryBits(int b) { this.entityData.set(DATA_SURGERY, (byte) b); }
	public int body() { return surgeryBits() & 3; }
	public boolean lying() { return body() != UP; }
	public boolean isHollow() { return (surgeryBits() & HOLLOW) != 0; }
	public boolean isBruised() { return (surgeryBits() & BRUISED) != 0; }
	public int sedatedTicks() { return sedated; }
	private void setBody(int b) { setSurgeryBits((surgeryBits() & ~3) | b); }

	/** Down it goes: it lies where it fell till the sedative wears off. */
	public void sedate(int ticks) {
		sedated = ticks;
		if (body() == UP) setBody(OUT_COLD);
		customer = null;
		this.setPathToEntity(null);
	}

	/** Lifted onto the table at x, y, z and strapped down, lying along it. */
	public void strapTo(int x, int y, int z, int facing) {
		tableX = x; tableY = y; tableZ = z; tableFacing = facing;
		setBody(STRAPPED);
		holdOnTable();
	}

	/** On its back on the table, its head at the headrest. The table's facing: 2..5 = north, south, west, east. */
	private void holdOnTable() {
		float yaw = tableFacing == 2 ? 0.0F : tableFacing == 3 ? 180.0F : tableFacing == 4 ? 270.0F : 90.0F;
		this.setPos(tableX + 0.5, tableY + 0.875, tableZ + 0.5);
		this.xd = this.yd = this.zd = 0.0;
		this.fallDistance = 0.0F;
		this.yRot = this.yRotO = this.yBodyRot = this.yBodyRotO = yaw;
	}

	/** The sedative's worn off (or the table's gone): it gets up. */
	private void wake() {
		sedated = 0;
		boolean wasOn = body() == STRAPPED;
		setBody(UP);
		tableY = -1;
		if (wasOn) this.setPos(this.x, this.y + 0.2, this.z);
	}

	/** Server: the stitched link holds - it wakes in a new trade. */
	public void newTrade(net.minecraft.core.entity.player.Player p, int prof) {
		if (prof < 0 || prof >= Villagers.PROFESSIONS.length) return;
		String was = professionName();
		this.setSkinVariant(prof);
		this.world.playSoundAtEntity(null, this, "random.pop", 0.8F, 0.8F);
		p.sendStatusMessage("The link holds: " + was + " > " + professionName() + ". It'll wake with a headache.");
	}

	/** Server: done right, through the eye - Hollow. */
	public void hollowed(net.minecraft.core.entity.player.Player p, boolean blindToo) {
		owner = p.username;
		blind = blind || blindToo;
		bruisedUntil = this.world.getTotalWorldTime() + WEEK;
		setSurgeryBits(surgeryBits() | HOLLOW | BRUISED);
		this.world.playSoundAtEntity(null, this, "random.hurt", 0.5F, 0.6F);
		p.sendStatusMessage(blindToo ? "Hollow - and blind in that eye. It will follow you when it wakes." : "Hollow. It will follow you when it wakes.");
	}

	/** Server: not deep enough, or swept short. Nothing changes, but it knows who did it. */
	public void remembers(net.minecraft.core.entity.player.Player p) {
		grudge = p.username;
		p.sendStatusMessage("Nothing changed. It will remember you did it.");
	}

	/** Server: into the core. It dies there on the table. */
	public void diedOnTable(net.minecraft.core.entity.player.Player p) {
		setBody(UP); tableY = -1; sedated = 0;
		p.sendStatusMessage("Its heart stops on the table.");
		this.hurt(p, 1000, net.minecraft.core.util.helper.DamageType.GENERIC);
	}

	@Override
	public void tick() {
		super.tick();
		if (this.world.isClientSide) return;
		if (body() == STRAPPED) {
			if (Surgery.table == null || this.world.getBlockId(tableX, tableY, tableZ) != Surgery.table.id()) setBody(OUT_COLD);   // the table's gone
			else holdOnTable();
		}
		if (sedated > 0 && --sedated == 0) wake();
		if (lying() && sedated <= 0) wake();
		if (isBruised() && this.world.getTotalWorldTime() > bruisedUntil) setSurgeryBits(surgeryBits() & ~BRUISED);
	}

	/** Who hit this villager last, and for how many more ticks that memory holds - the Defendor reads these. */
	public net.minecraft.core.entity.Entity vilLastAttacker;
	public int vilLastAttackerTicks;

	@Override
	public boolean hurt(net.minecraft.core.entity.Entity attacker, int damage, net.minecraft.core.util.helper.DamageType type) {
		boolean did = super.hurt(attacker, damage, type);
		if (did && attacker != null && attacker != this && !this.world.isClientSide) {
			vilLastAttacker = attacker;
			vilLastAttackerTicks = 100;
		}
		return did;
	}

	public int profession() { return Math.floorMod(this.getSkinVariant(), Villagers.PROFESSIONS.length); }

	public String professionName() {
		String p = Villagers.PROFESSIONS[profession()];
		return Character.toUpperCase(p.charAt(0)) + p.substring(1);
	}

	@Override public int getMaxHealth() { return 20; }
	@Override protected boolean canDespawn() { return false; }
	@Override public String getLivingSound() { return null; }

	// who it is dealing with: it stands still and faces them until they walk off
	private Player customer;
	private int customerTicks;

	@Override
	protected boolean isMovementCeased() { return customer != null || lying() || (isHollow() && waiting); }

	/** Wandering as usual, plus what makes it feel alive: it turns its head, a little each tick, to watch whoever is near. */
	@Override
	protected void updateAI() {
		if (lying()) return;                                     // out cold: no wandering, no looking about
		super.updateAI();
		if (vilLastAttackerTicks > 0 && --vilLastAttackerTicks == 0) vilLastAttacker = null;
		if (isHollow()) {                                        // it doesn't look at anyone; it follows whoever did it
			net.minecraft.core.entity.player.Player o = owner == null ? null : this.world.getPlayerEntityByName(owner);
			if (o != null && !waiting && this.distanceToSqr(o) > 4 * 4 && this.distanceToSqr(o) < 32 * 32 && this.tickCount % 20 == 0)
				this.setPathToEntity(this.world.getPathToEntity(this, o, 24.0F));
			return;
		}
		if (customer != null && (--customerTicks <= 0 || !customer.isAlive() || this.distanceToSqr(customer) > 6 * 6)) customer = null;
		Player watch = customer != null ? customer : (this.hasPath() ? null : this.world.getClosestPlayerToEntity(this, 6.0));
		if (watch != null) this.lookAt(watch, 8.0F, 20.0F);
	}

	@Override
	public boolean interact(Player player) {
		if (this.world.isClientSide) return true;
		ItemStack held = player.inventory.getCurrentItem();
		if (held != null && held.getItem() == Surgery.sedative) {             // put it under
			if (lying()) { player.sendStatusMessage("It's already out cold."); return true; }
			sedate(Surgery.SEDATION);
			held.consumeItem(player);
			if (held.stackSize <= 0) player.inventory.setItem(player.inventory.getCurrentSlot(), null);
			this.world.playSoundAtEntity(null, this, "random.drink", 0.7F, 0.8F);
			player.sendStatusMessage("It sways, and goes down. Three minutes, then it wakes.");
			return true;
		}
		if (lying()) { player.sendStatusMessage(body() == STRAPPED ? "Strapped down and out cold. Click the table to operate." : "Out cold. Click an Operating Table nearby to lift it on."); return true; }
		if (isHollow()) {
			if (player.username != null && player.username.equals(owner)) {
				waiting = !waiting;
				if (waiting) this.setPathToEntity(null);
				player.sendStatusMessage(waiting ? "It stops, and waits." : "It follows you.");
			} else player.sendStatusMessage("It stares through you.");
			return true;
		}
		if (grudge != null && grudge.equals(player.username)) {
			player.sendStatusMessage("It remembers what you did. It won't deal with you.");
			return true;
		}
		// the Tailor's Shears re-dress the villager as the next profession
		if (held != null && held.getItem() == Villagers.tailorShears) {
			int next = Math.floorMod(this.getSkinVariant() + 1, Villagers.PROFESSIONS.length);
			this.setSkinVariant(next);
			this.world.playSoundAtEntity(null, this, "random.pop", 0.8F, 1.2F);
			player.sendStatusMessage("Snip, stitch - now dressed as a " + Villagers.PROFESSIONS[next] + " (trades change with the outfit).");
			return true;
		}
		customer = player;
		customerTicks = 20 * 30;
		if (Inhuman.is(player) && !Inhuman.headCovered(player)) {
			player.sendStatusMessage("The villager shrinks from you. Cover your face and they may still deal.");
			return true;
		}
		NetworkHandler.sendToPlayer(player, new OpenTradeMsg(this.id, profession(), pricePercent(player)));
		return true;
	}

	private static int pricePercent(Player player) { return Inhuman.is(player) ? Inhuman.COVERED_PRICE_PERCENT : 100; }

	/** Server side: do offer number `index` for this player, if they really carry the price. */
	public void trade(Player player, int index) {
		Trades.Offer[] offers = Trades.of(profession());
		if (index < 0 || index >= offers.length) return;
		Trades.Offer o = offers[index];
		if (Inhuman.is(player) && !Inhuman.headCovered(player)) return;
		int price = o.price(pricePercent(player));
		ItemStack[] inv = player.inventory.mainInventory;
		int have = 0;
		for (ItemStack s : inv) if (s != null && s.getItem() == o.want) have += s.stackSize;
		if (have < price) return;
		int owed = price;
		for (int i = 0; i < inv.length && owed > 0; i++) {
			ItemStack s = inv[i];
			if (s == null || s.getItem() != o.want) continue;
			int take = Math.min(owed, s.stackSize);
			s.stackSize -= take;
			owed -= take;
			if (s.stackSize <= 0) player.inventory.setItem(i, null);
		}
		ItemStack out = o.given();
		player.inventory.insertItem(out, true);
		if (out.stackSize > 0) player.dropPlayerItem(out);
		player.inventory.setChanged();
		this.world.playSoundAtEntity(null, this, "random.pop", 0.6F, 1.0F + (this.world.rand.nextFloat() - 0.5F) * 0.3F);
	}

	/** Villagers don't vanish in a puff of smoke: the body falls and becomes its carcass (see Corpses). */
	@Override
	public void onDeath(net.minecraft.core.entity.Entity attacker) {
		super.onDeath(attacker);
	}

	@Override
	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		tag.putInt("Sedated", sedated);
		tag.putInt("SurgeryBits", surgeryBits());
		tag.putInt("TableX", tableX); tag.putInt("TableY", tableY); tag.putInt("TableZ", tableZ); tag.putInt("TableFacing", tableFacing);
		tag.putLong("BruisedUntil", bruisedUntil);
		tag.putBoolean("Blind", blind); tag.putBoolean("Waiting", waiting);
		if (owner != null) tag.putString("HollowOwner", owner);
		if (grudge != null) tag.putString("Grudge", grudge);
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		sedated = tag.getInteger("Sedated");
		setSurgeryBits(tag.getInteger("SurgeryBits"));
		tableX = tag.getInteger("TableX"); tableY = tag.containsKey("TableY") ? tag.getInteger("TableY") : -1; tableZ = tag.getInteger("TableZ");
		tableFacing = tag.getInteger("TableFacing");
		bruisedUntil = tag.getLong("BruisedUntil");
		blind = tag.getBoolean("Blind"); waiting = tag.getBoolean("Waiting");
		owner = tag.containsKey("HollowOwner") ? tag.getString("HollowOwner") : null;
		grudge = tag.containsKey("Grudge") ? tag.getString("Grudge") : null;
	}
}
