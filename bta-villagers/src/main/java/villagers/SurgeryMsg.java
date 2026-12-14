package villagers;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import turniplabs.halplibe.helper.network.NetworkMessage;
import turniplabs.halplibe.helper.network.UniversalPacket;

/**
 * Client to server: how an operation went. kind SKULL: outcome OK (value = the new trade) or DIED. kind EYE: outcome
 * OK (value 1 if it was swept too wide - blind in that eye), NOTHING (not deep enough, or swept short), or DIED.
 */
public class SurgeryMsg implements NetworkMessage {
	public static final int SKULL = 0, EYE = 1;
	public static final int OK = 0, DIED = 1, NOTHING = 2;
	int entity, x, y, z, kind, outcome, value;

	public SurgeryMsg() {}
	public SurgeryMsg(int entity, int x, int y, int z, int kind, int outcome, int value) {
		this.entity = entity; this.x = x; this.y = y; this.z = z; this.kind = kind; this.outcome = outcome; this.value = value;
	}

	@Override public void encodeToUniversalPacket(UniversalPacket buf) {
		buf.writeInt(entity); buf.writeInt(x); buf.writeInt(y); buf.writeInt(z); buf.writeInt(kind); buf.writeInt(outcome); buf.writeInt(value);
	}
	@Override public void decodeFromUniversalPacket(UniversalPacket buf) {
		entity = buf.readInt(); x = buf.readInt(); y = buf.readInt(); z = buf.readInt(); kind = buf.readInt(); outcome = buf.readInt(); value = buf.readInt();
	}

	@Override
	public void handle(NetworkContext ctx) {
		Player p = ctx.player;
		if (p == null || p.world == null || p.world.isClientSide) return;
		apply(p, entity, x, y, z, kind, outcome, value);
	}

	/** Server side: check it's all really there - the table, the villager on it, gloves, the tools - and do it. */
	public static boolean apply(Player p, int entity, int x, int y, int z, int kind, int outcome, int value) {
		double dx = p.x - (x + 0.5), dy = p.y - (y + 0.5), dz = p.z - (z + 0.5);
		if (dx * dx + dy * dy + dz * dz > 8 * 8) return false;
		if (Surgery.table == null || p.world.getBlockId(x, y, z) != Surgery.table.id()) return false;
		Entity e = p.world.getEntityByID(entity);
		if (!(e instanceof MobVillager)) return false;
		MobVillager v = (MobVillager) e;
		if (!v.isAlive() || v.body() != MobVillager.STRAPPED || v.tableX != x || v.tableY != y || v.tableZ != z) return false;
		if (!Surgery.has(p, Surgery.gloves)) return false;
		if (kind == SKULL) {
			if (!Surgery.has(p, Surgery.boneSaw) || !Surgery.has(p, Surgery.suture)) return false;
			Surgery.useUp(p, Surgery.boneSaw);
			Surgery.useUp(p, Surgery.suture);
			if (outcome == OK) v.newTrade(p, value);
			else v.diedOnTable(p);
			return true;
		}
		if (kind == EYE) {
			if (!Surgery.has(p, Surgery.orbitoclast)) return false;
			Surgery.useUp(p, Surgery.orbitoclast);
			if (outcome == OK) v.hollowed(p, value != 0);
			else if (outcome == NOTHING) v.remembers(p);
			else v.diedOnTable(p);
			return true;
		}
		return false;
	}
}
