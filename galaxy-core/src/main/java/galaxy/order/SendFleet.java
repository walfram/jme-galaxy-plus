package galaxy.order;

import galaxy.Order;
import galaxy.Planet;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.context.RaceVisibility;
import galaxy.context.SendingRange;
import galaxy.context.ShipGroups;
import galaxy.ship.ShipGroup;

import java.util.List;

/**
 * Sends a whole fleet to another planet, by the rules of {@link SendShipGroup}. It travels at the speed of its
 * slowest group. Sending it to the planet it starts from cancels the launch.
 */
public final class SendFleet implements Order {
	private final Race race;
	private final String name;
	private final Planet destination;

	public SendFleet(Race race, String name, Planet destination) {
		this.race = race;
		this.name = name;
		this.destination = destination;
	}

	@Override
	public Race race() {
		return race;
	}

	@Override
	public void applyTo(GameContext context) {
		ShipGroups shipGroups = context.shipGroups();
		List<ShipGroup> groups = shipGroups.fleet(race, name);

		for (ShipGroup group : groups) {
			if (shipGroups.departurePlanet(group).isEmpty()) {
				throw new IllegalStateException("Fleet %s can't start, ship group %s isn't ready".formatted(name, group.label()));
			}
			if (group.speed() <= 0.0) {
				throw new IllegalStateException("Fleet %s can't start, the speed of ship group %s is zero".formatted(name, group.label()));
			}
		}

		SendingRange range = new SendingRange(race, context.planets(), context.map());
		if (!range.covers(destination)) {
			throw new IllegalStateException(range.explain(destination, new RaceVisibility(race, context).nameOf(destination)));
		}

		if (shipGroups.departurePlanet(groups.getFirst()).filter(destination::equals).isPresent()) {
			groups.forEach(shipGroups::cancelLaunch);
		} else {
			groups.forEach(group -> shipGroups.launch(group, destination));
		}
	}
}
