package villagers;

import turniplabs.halplibe.helper.EnvironmentHelper;
import turniplabs.halplibe.helper.network.NetworkMessage;
import turniplabs.halplibe.helper.network.UniversalPacket;

/** Server to client: open the operating screen for the villager strapped to the table at x, y, z. */
public class OpenSurgeryMsg implements NetworkMessage {
	int entity, x, y, z, profession, sedated, tools;

	public OpenSurgeryMsg() {}
	public OpenSurgeryMsg(int entity, int x, int y, int z, int profession, int sedated, int tools) {
		this.entity = entity; this.x = x; this.y = y; this.z = z; this.profession = profession; this.sedated = sedated; this.tools = tools;
	}

	@Override public void encodeToUniversalPacket(UniversalPacket buf) {
		buf.writeInt(entity); buf.writeInt(x); buf.writeInt(y); buf.writeInt(z); buf.writeInt(profession); buf.writeInt(sedated); buf.writeInt(tools);
	}
	@Override public void decodeFromUniversalPacket(UniversalPacket buf) {
		entity = buf.readInt(); x = buf.readInt(); y = buf.readInt(); z = buf.readInt(); profession = buf.readInt(); sedated = buf.readInt(); tools = buf.readInt();
	}

	@Override
	public void handle(NetworkContext ctx) {
		if (EnvironmentHelper.isMultiplayerServer()) return;
		ClientHooks.openSurgery(entity, x, y, z, profession, sedated, tools);
	}
}
