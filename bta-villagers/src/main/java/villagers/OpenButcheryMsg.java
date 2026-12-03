package villagers;

import turniplabs.halplibe.helper.EnvironmentHelper;
import turniplabs.halplibe.helper.network.NetworkMessage;
import turniplabs.halplibe.helper.network.UniversalPacket;

/** Server to client: open the butchery window for the hook at this position. */
public class OpenButcheryMsg implements NetworkMessage {
	int x, y, z, stage, rot, organs, kind;

	public OpenButcheryMsg() {}
	public OpenButcheryMsg(int x, int y, int z, int stage, int rot, int organs, int kind) {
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
		ClientHooks.openButchery(x, y, z, stage, rot, organs, kind);
	}
}
