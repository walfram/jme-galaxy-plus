package galaxy.upgrade;

import java.util.List;

/**
 * Upgrades of ships at one planet, made together. If the planet hasn't enough effort for all, each of them gets the
 * same part of its upgrade.
 *
 * @param wanted what the player wants
 * @param effort the planet has left
 */
public record JointUpgrade(List<ShipUpgrade> wanted, double effort) {

	public JointUpgrade {
		wanted = List.copyOf(wanted);
	}

	/**
	 * Whether there is effort, and every one of the upgrades improves its ships. Otherwise it is refused.
	 */
	public boolean isPossible() {
		return effort > 0.0 && wanted.stream().allMatch(ShipUpgrade::isUseful);
	}

	/**
	 * What the effort is enough for, in the order of the wanted ones.
	 */
	public List<ShipUpgrade> affordable() {
		double cost = cost(wanted);
		return effort < cost ? wanted.stream().map(upgrade -> upgrade.partly(effort / cost)).toList() : wanted;
	}

	/**
	 * What the planet pays. The levels of a part are rounded, so they can be worth a little more than the effort, but the
	 * planet doesn't pay more than it has.
	 */
	public double spent() {
		return Math.min(effort, cost(affordable()));
	}

	private double cost(List<ShipUpgrade> upgrades) {
		return upgrades.stream().mapToDouble(ShipUpgrade::cost).sum();
	}
}
