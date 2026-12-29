package galaxy.plus.snapshot;

import galaxy.Diplomacy;
import galaxy.race.RaceId;

import java.util.stream.Stream;

/**
 * How the player can treat another race, with what the player reads about it.
 */
public enum Policy {
	WAR(Diplomacy.WAR, "War", "Your ships attack %s everywhere."),
	GUARD(Diplomacy.GUARD, "Guard", "Your ships attack %s only at your own planets."),
	PEACE(Diplomacy.PEACE, "Peace", "Your ships don't attack %s, but they shoot back.");

	private final Diplomacy diplomacy;
	private final String label;
	private final String effect;

	Policy(Diplomacy diplomacy, String label, String effect) {
		this.diplomacy = diplomacy;
		this.label = label;
		this.effect = effect;
	}

	public static Policy of(Diplomacy diplomacy) {
		return Stream.of(values()).filter(policy -> policy.diplomacy == diplomacy).findFirst()
				.orElseThrow(() -> new IllegalArgumentException("No policy is for %s".formatted(diplomacy)));
	}

	public Diplomacy diplomacy() {
		return diplomacy;
	}

	public String label() {
		return label;
	}

	/**
	 * What it means for the ships of the player.
	 */
	public String effectOn(RaceId other) {
		return effect.formatted(other.value());
	}
}
