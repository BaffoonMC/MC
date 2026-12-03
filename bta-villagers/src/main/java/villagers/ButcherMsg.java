package villagers;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import turniplabs.halplibe.helper.network.NetworkMessage;
import turniplabs.halplibe.helper.network.UniversalPacket;

/** Client to server: a cut was chosen in the butchery window. 0 flays a stage; 1..6 take organ action-1. */
public class ButcherMsg implements NetworkMessage {
	int x, y, z, action;

	public ButcherMsg() {}
	public ButcherMsg(int x, int y, int z, int action) { this.x = x; this.y = y; this.z = z; this.action = action; }

	@Override public void encodeToUniversalPacket(UniversalPacket buf) {
		buf.writeInt(x); buf.writeInt(y); buf.writeInt(z); buf.writeInt(action);
	}
	@Override public void decodeFromUniversalPacket(UniversalPacket buf) {
		x = buf.readInt(); y = buf.readInt(); z = buf.readInt(); action = buf.readInt();
	}

	@Override
	public void handle(NetworkContext ctx) {
		Player p = ctx.player;
		if (p == null || p.world == null || p.world.isClientSide) return;
		double dx = p.x - (x + 0.5), dy = p.y - (y + 0.5), dz = p.z - (z + 0.5);
		if (dx * dx + dy * dy + dz * dz > 8 * 8) return;
		if (p.world.getBlockId(x, y, z) != Flaying.meatHook.id()) return;
		ItemStack held = p.getHeldItem();
		if (held == null || held.getItem() != Flaying.knife) return;
		if (action == 0) BlockLogicMeatHook.flay(p.world, x, y, z, p);
		else BlockLogicMeatHook.extract(p.world, x, y, z, action - 1, p);
		held.damageItem(1, p);
	}
}
