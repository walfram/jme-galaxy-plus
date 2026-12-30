package galaxy.plus.snapshot.ships;

import java.util.List;

/**
 * The tech levels of some ships and how they can be raised.
 *
 * @param note what the player should know about it, or an empty text
 */
public record Upgrades(List<UpgradeOffer> offers, String note) {

	public Upgrades {
		offers = List.copyOf(offers);
	}

	/**
	 * Nothing is known.
	 */
	public Upgrades() {
		this(List.of(), "");
	}
}
