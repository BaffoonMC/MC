package villagers;

/**
 * What the Spherists write. Each note is its lines, top to bottom; a line starting with ">" is the sign-off,
 * written further right and lower down, the way a letter ends. Kept apart from the screen so the server side
 * (which picks a note to drop) never touches client classes.
 */
public final class SpheristNotes {
	private SpheristNotes() {}

	public static final String[][] NOTES = {
		{"Hello,", "We saw your little house from the hill.", "It is very square. We can fix that.", ">Warmly,", ">the Spherists"},
		{"Dear neighbour,", "Your villagers have been chosen.", "Please leave the door open tonight.", "It saves us breaking it.", ">Sincerely,", ">the Spherists"},
		{"To whoever is reading this,", "The Sphere is watching you read this.", "", "It has finished now.", ">the Spherists"},
		{"Hello,", "We borowed some of your villagers.", "We will not be giving them back.", "They are part of something bigger now.", ">Love,", ">the Spherists"},
		{"NOTICE", "This village is closed.", "Everyone has gone to see the Sphere.", "Do not follow us.", "", "(follow us)", ">the Spherists"},
		{"Dear friend,", "The Bearer says hello.", "It can not say it itself.", "We sewed its mouth shut.", ">Yours,", ">the Spherists"},
		{"Hello again,", "You keep taking the bodies down.", "We keep putting them back up.", "This is fun for us.", ">the Spherists"},
		{"Dear sir or madam,", "We are coming to your house tonight.", "Please put your torches out,", "they hurt our eyes.", ">Kind regards,", ">the Spherists"},
		{"Orders.", "Find more doors. Find more villagers.", "The plank is getting light.", "Bring me a fresh one.", ">- the Apostle"},
		{"Hello,", "We are having a gathering at the stakes.", "Bring a villager. Bring two.", "Everyone is round there.", ">See you soon,", ">the Spherists"},
		{"Dear house,", "We knocked but nobody answered.", "So we let ourselves in.", "Thank you for the beds.", ">Sincerely,", ">the Spherists"},
		{"Hello,", "Do not go into the Foam.", "", "Unless you want to.", "We would like it if you did.", ">the Spherists"},
	};

	public static int count() { return NOTES.length; }
}
