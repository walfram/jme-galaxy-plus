package galaxy.order;

import galaxy.Order;
import galaxy.Planet;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.ship.ShipGroup;

import java.util.List;

/**
 * Takes all ship groups of a fleet apart, by the rules of {@link ScrapShipGroup}.
 */
public final class ScrapFleet implements Order {
	private final Race race;
	private final String name;

	public ScrapFleet(Race race, String name) {
		this.race = race;
		this.name = name;
	}

	@Override
	public Race race() {
		return race;
	}

	@Override
	public void applyTo(GameContext context) {
		List<ShipGroup> groups = context.shipGroups().fleet(race, name);
		Planet planet = context.shipGroups().planetInReach(groups.getFirst())
				.orElseThrow(() -> new IllegalStateException("Fleet %s is not at a planet".formatted(name)));

		Scrap scrap = new Scrap(race, planet);
		groups.forEach(group -> scrap.takeApart(group, context));
	}
}
