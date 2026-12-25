package galaxy.order;

import galaxy.Order;
import galaxy.Planet;
import galaxy.Race;
import galaxy.cargo.Colonists;
import galaxy.context.GameContext;
import galaxy.ship.ShipGroup;

import java.util.List;

/**
 * Unloads everything a fleet carries, by the rules of {@link UnloadShipGroup}. If one group can't unload its
 * cargo at the planet, none does.
 */
public final class UnloadFleet implements Order {
	private final Race race;
	private final String name;

	public UnloadFleet(Race race, String name) {
		this.race = race;
		this.name = name;
	}

	@Override
	public Race race() {
		return race;
	}

	@Override
	public void applyTo(GameContext context) {
		List<ShipGroup> loaded = context.shipGroups().fleet(race, name).stream()
				.filter(group -> group.cargo().quantity() > 0.0)
				.toList();
		if (loaded.isEmpty()) {
			throw new IllegalStateException("Fleet %s has no cargo on board".formatted(name));
		}

		Planet planet = context.shipGroups().planetInReach(loaded.getFirst())
				.orElseThrow(() -> new IllegalStateException("Fleet %s is not at a planet".formatted(name)));
		boolean colonists = loaded.stream().anyMatch(group -> group.cargo() instanceof Colonists);
		if (colonists && planet.owner().filter(owner -> !owner.equals(race)).isPresent()) {
			throw new IllegalStateException("Planet %s belongs to another race, cannot unload colonists".formatted(planet.planetId()));
		}

		loaded.forEach(group -> new UnloadShipGroup(race, group).applyTo(context));
	}
}
