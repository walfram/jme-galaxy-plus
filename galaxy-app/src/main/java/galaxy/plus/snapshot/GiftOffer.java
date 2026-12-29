package galaxy.plus.snapshot;

import galaxy.ship.ShipGroupId;

import java.util.List;
import java.util.Optional;

/**
 * Some ships of a group that the player could give away.
 *
 * @param fleet      the one they are in, which could be given as a whole; empty if they are in none
 * @param recipients the other races in the game
 */
public record GiftOffer(ShipGroupId group, int ships, String design, Optional<FleetFacts> fleet, List<RaceSnapshot> recipients) {

	public GiftOffer {
		recipients = List.copyOf(recipients);
	}

	GiftOffer(ShipGroupSnapshot group, int ships, FleetFacts fleet, List<RaceSnapshot> recipients) {
		this(group.id(), ships, group.design().name(), Optional.of(fleet).filter(facts -> facts.name().isPresent()), recipients);
	}

	public String text() {
		return "Give %d x %s away? They change owner at once, with cargo and design.".formatted(ships, design);
	}

	/**
	 * Empty if they are in no fleet.
	 */
	public Optional<String> fleetText() {
		return fleet.map(facts -> "Or all of " + facts.text());
	}

	/**
	 * The race and how the player treats it, such as "Green (War)".
	 */
	public String label(RaceSnapshot recipient) {
		return "%s (%s)".formatted(recipient.id().value(), recipient.treatment());
	}
}
