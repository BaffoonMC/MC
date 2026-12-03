package villagers;

import net.minecraft.core.block.entity.TileEntity;
import turniplabs.halplibe.helper.EnvironmentHelper;
import turniplabs.halplibe.helper.network.NetworkMessage;
import turniplabs.halplibe.helper.network.UniversalPacket;

/** Server to client: what the meat hook at this position holds, so it draws right. */
public class SyncHookMsg implements NetworkMessage {
	int x, y, z, stage, rot, organs, kind;

	public SyncHookMsg() {}
	public SyncHookMsg(int x, int y, int z, int stage, int rot, int organs, int kind) {
		this.x = x; this.y = y; this.z = z; this.stage = stage; this.rot = rot; this.organs = organs; this.kind = kind;
	}

	@Override public void encodeToUniversalPacket(UniversalPacket buf) {
		buf.writeInt(x); buf.writeInt(y); buf.writeInt(z); buf.writeInt(stage); buf.writeInt(rot); buf.writeInt(organs); buf.writeInt(kind);
	}
	@Override public void decodeFromUniversalPacket(UniversalPacket buf) {
		x = buf.readInt(); y = buf.readInt(); z = buf.readInt(); stage = buf.readInt(); rot = buf.readInt(); organs = buf.readInt(); kind = buf.readInt();
	}

	@Override
	public void handle(NetworkContext ctx) {
		if (EnvironmentHelper.isMultiplayerServer()) return;
		ClientHooks.syncHook(x, y, z, stage, rot, organs, kind);
	}
}
