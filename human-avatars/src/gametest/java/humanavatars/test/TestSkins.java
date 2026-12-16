package humanavatars.test;

import net.minecraft.resources.Identifier;

/** The test's own skin (with an outer layer) and cape, drawn for these tests: one kept in memory as a downloaded skin would be. */
public final class TestSkins {
	private TestSkins() {}

	public static volatile boolean active;
	/** Whether the test cape is worn (off for the elytra, which would otherwise take its picture from the cape). */
	public static volatile boolean cape = true;
	public static final Identifier SKIN = Identifier.fromNamespaceAndPath("humanavatars-test", "textures/entity/test_skin.png");
	public static final Identifier SKIN_IN_MEMORY = Identifier.fromNamespaceAndPath("humanavatars-test", "downloaded/test_skin");
	public static final Identifier CAPE = Identifier.fromNamespaceAndPath("humanavatars-test", "textures/entity/test_cape.png");
}
