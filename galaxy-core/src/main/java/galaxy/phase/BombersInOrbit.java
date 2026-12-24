package galaxy.phase;

import galaxy.Planet;
import galaxy.Race;
import galaxy.context.ShipGroups;
import galaxy.ship.ShipGroup;
import galaxy.state.InOrbit;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The races that bomb each planet: those with armed ships in orbit that are at war with its owner
 * there. The one with the most damage comes first.
 */
final class BombersInOrbit {
	private static final Comparator<Bomber> MOST_DAMAGE_FIRST = Comparator.comparingDouble(Bomber::damage).reversed();

	private final ShipGroups shipGroups;

	BombersInOrbit(ShipGroups shipGroups) {
		this.shipGroups = shipGroups;
	}

	Map<Planet, List<Bomber>> value() {
		Map<Planet, Map<Race, Double>> damages = new LinkedHashMap<>();
		for (InOrbit state : shipGroups.orbiting()) {
			if (bombs(state.group(), state.planet())) {
				damages.computeIfAbsent(state.planet(), planet -> new LinkedHashMap<>())
						.merge(state.group().owner(), state.group().bombingValue(), Double::sum);
			}
		}

		Map<Planet, List<Bomber>> bombers = new LinkedHashMap<>();
		damages.forEach((planet, races) -> bombers.put(planet, races.entrySet().stream()
				.map(entry -> new Bomber(entry.getKey(), entry.getValue()))
				.sorted(MOST_DAMAGE_FIRST)
				.toList()));
		return bombers;
	}

	private boolean bombs(ShipGroup group, Planet planet) {
		return group.type().weapons().guns() > 0
				&& planet.owner().filter(owner -> group.owner().atWarWith(owner, planet)).isPresent();
	}
}
