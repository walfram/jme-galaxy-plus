package galaxy.order;

import galaxy.Order;
import galaxy.Planet;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.ship.ShipGroup;

/**
 * Takes a ship group apart at any planet, which gets its mass as materials and capital. Cargo becomes materials,
 * but <b>colonists are lost</b>, so unload them first.
 */
public final class ScrapShipGroup implements Order {
	private final Race race;
	private final ShipGroup shipGroup;

	public ScrapShipGroup(Race race, ShipGroup shipGroup) {
		this.race = race;
		this.shipGroup = shipGroup;
	}

	@Override
	public Race race() {
		return race;
	}

	@Override
	public void applyTo(GameContext context) {
		new Scrap(race, check(context)).takeApart(shipGroup, context);
	}

	/**
	 * Refuses what can't be scrapped, but changes nothing.
	 *
	 * @return the planet that gets what is left
	 */
	Planet check(GameContext context) {
		if (!shipGroup.owner().equals(race)) {
			throw new IllegalArgumentException("Ship group %s does not belong to race %s".formatted(shipGroup.shipGroupId(), race.raceId()));
		}

		return context.shipGroups().planetInReach(shipGroup)
				.orElseThrow(() -> new IllegalStateException("Ship group %s is not at a planet".formatted(shipGroup.shipGroupId())));
	}
}
