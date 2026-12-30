package galaxy.plus.snapshot.draft;

import java.util.Optional;

/**
 * A name for a planet, a ship design, a science or a fleet, just as the player typed it.
 */
public record TypedName(String text) {
	// longer names don't fit into the lists
	private static final int LONGEST = 15;
	// what the font can show
	private static final String READABLE = "[ -~]*";

	/**
	 * The name itself. Spaces around it don't count.
	 */
	public String value() {
		return text.strip();
	}

	/**
	 * Why it can't be used, if it can't. Whether it is still free is not checked here.
	 */
	public Optional<String> problem() {
		if (text.isBlank()) {
			return Optional.of("Type a name first");
		}
		if (value().length() > LONGEST) {
			return Optional.of("A name can have at most %d characters".formatted(LONGEST));
		}
		return text.matches(READABLE) ? Optional.empty() : Optional.of("A name can only have English letters, digits and common signs");
	}
}
