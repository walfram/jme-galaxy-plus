package galaxy.order;

import galaxy.Order;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.ship.ShipGroup;

/**
 * Puts a ship group into a fleet at the same place. If the race has no fleet with this name, the group starts
 * one. It leaves the fleet it was in.
 */
public final class JoinFleet implements Order {
	private final Race race;
	private final ShipGroup shipGroup;
	private final String name;

	public JoinFleet(Race race, ShipGroup shipGroup, String name) {
		this.race = race;
		this.shipGroup = shipGroup;
		this.name = name;
	}

	@Override
	public Race race() {
		return race;
	}

	@Override
	public void applyTo(GameContext context) {
		check(context);
		context.shipGroups().joinFleet(shipGroup, name);
	}

	/**
	 * Refuses the order if it can't be carried out. Changes nothing.
	 */
	void check(GameContext context) {
		if (!shipGroup.owner().equals(race)) {
			throw new IllegalArgumentException("Ship group %s does not belong to race %s".formatted(shipGroup.label(), race.raceId().value()));
		}
		if (context.shipGroups().fleetOf(shipGroup).filter(name::equals).isPresent()) {
			throw new IllegalStateException("Ship group %s is already in fleet %s".formatted(shipGroup.label(), name));
		}
		if (name.isBlank()) {
			throw new IllegalArgumentException("A fleet needs a name");
		}
		context.shipGroups().requireCanJoinFleet(shipGroup, name);
	}
}
