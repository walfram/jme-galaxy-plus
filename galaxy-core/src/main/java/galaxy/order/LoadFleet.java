package galaxy.order;

import galaxy.GalaxyConstants;
import galaxy.Order;
import galaxy.Planet;
import galaxy.Race;
import galaxy.cargo.Cargo;
import galaxy.context.GameContext;
import galaxy.ship.ShipGroup;

import java.util.List;

/**
 * Loads as much of one kind of cargo as fits into a fleet, or all the planet has. Every group gets the same part
 * of its free space filled. Groups with other cargo are left out. Port of OpenGS's {@code LoadShips} for fleets.
 */
public final class LoadFleet implements Order {
	private final Race race;
	private final String name;
	private final Cargo cargo;

	/**
	 * @param cargo what to load; its quantity doesn't matter
	 */
	public LoadFleet(Race race, String name, Cargo cargo) {
		this.race = race;
		this.name = name;
		this.cargo = cargo;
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
		if (planet.owner().filter(race::equals).isEmpty()) {
			throw new IllegalStateException("Planet %s is not owned by %s, cannot load fleet".formatted(planet.planetId(), race.raceId()));
		}

		List<ShipGroup> loading = groups.stream()
				.filter(group -> group.cargo().combinedWith(cargo).isPresent())
				.toList();
		double free = loading.stream().mapToDouble(ShipGroup::availableCapacity).sum();
		if (free <= GalaxyConstants.ROUNDING_TOLERANCE) {
			throw new IllegalStateException("Fleet %s has no free space for this cargo".formatted(name));
		}
		double stock = planet.stockOf(cargo).quantity();
		if (stock <= 0.0) {
			throw new IllegalStateException("Planet %s has nothing to load for fleet %s".formatted(planet.planetId(), name));
		}

		double part = Math.min(free, stock) / free;
		loading.forEach(group -> group.loadFrom(planet, cargo, group.availableCapacity() * part));
	}
}
