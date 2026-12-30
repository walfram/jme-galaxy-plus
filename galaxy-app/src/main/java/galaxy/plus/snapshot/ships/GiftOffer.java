package galaxy.plus.snapshot.ships;

import galaxy.plus.snapshot.RaceSnapshot;

import java.util.List;

/**
 * Some ships that the player could give away.
 *
 * @param recipients the other races in the game
 */
public record GiftOffer(ShipSelection ships, List<RaceSnapshot> recipients) {

	public GiftOffer {
		recipients = List.copyOf(recipients);
	}

	public String text() {
		return "Give %s away? They change owner at once, with cargo and design.".formatted(ships.text());
	}

	/**
	 * The race and how the player treats it, such as "Green (War)".
	 */
	public String label(RaceSnapshot recipient) {
		return "%s (%s)".formatted(recipient.id().value(), recipient.treatment());
	}
}
