package galaxy.plus.snapshot.ships;

import galaxy.plus.snapshot.Amount;
import galaxy.upgrade.UpgradeTarget;

/**
 * One upgrade of some ships.
 *
 * @param name   of the tech, or "All"
 * @param target what to order
 * @param level  now, and what it would become; for all techs together only whether the effort isn't enough
 * @param effort it costs the planet; 0 if the ships can't be upgraded this way now
 */
public record UpgradeOffer(String name, UpgradeTarget target, String level, double effort) {

	public boolean isPossible() {
		return effort > 0.0;
	}

	/**
	 * The effort, or an empty text if the ships can't be upgraded this way now.
	 */
	public String cost() {
		return isPossible() ? new Amount(effort).text() : "";
	}
}
