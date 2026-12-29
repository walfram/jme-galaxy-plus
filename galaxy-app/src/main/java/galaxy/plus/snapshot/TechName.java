package galaxy.plus.snapshot;

import galaxy.Tech;

import java.util.Locale;

/**
 * A tech as the player reads it, such as "Engines".
 */
public record TechName(Tech tech) {

	public String text() {
		return tech.name().charAt(0) + inSentence().substring(1);
	}

	String inSentence() {
		return tech.name().toLowerCase(Locale.ROOT);
	}
}
