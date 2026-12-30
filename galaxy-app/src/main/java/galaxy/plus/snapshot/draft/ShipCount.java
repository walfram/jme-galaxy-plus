package galaxy.plus.snapshot.draft;

import java.util.Optional;

/**
 * How many ships of a group the player means, just as they typed it.
 *
 * @param most ships in the group
 */
public record ShipCount(String text, int most) {
	// more digits than any group has, but few enough for an int
	private static final String WHOLE_NUMBER = "\\d{1,9}";

	/**
	 * The whole group.
	 */
	public ShipCount(int most) {
		this(String.valueOf(most), most);
	}

	/**
	 * Empty if the group doesn't have that many, or the text is no number.
	 */
	public Optional<Integer> number() {
		return Optional.of(text.strip()).filter(typed -> typed.matches(WHOLE_NUMBER)).map(Integer::valueOf)
				.filter(ships -> ships >= 1 && ships <= most);
	}

	public ShipCount changed(int by) {
		int changed = Math.clamp((long) number().orElse(most) + by, 1, most);
		return new ShipCount(String.valueOf(changed), most);
	}
}
