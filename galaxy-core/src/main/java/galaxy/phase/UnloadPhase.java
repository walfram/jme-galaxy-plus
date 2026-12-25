package galaxy.phase;

import galaxy.Phase;
import galaxy.Planet;
import galaxy.Race;
import galaxy.cargo.Cargo;
import galaxy.cargo.Colonists;
import galaxy.cargo.EmptyCargo;
import galaxy.context.GameContext;
import galaxy.context.NewColony;
import galaxy.state.InOrbit;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;

/**
 * Unloads all cargo of ship groups at the end of a cargo route of their race, and at any planet of their own
 * race if it wants that. Colonists settle a free planet. Groups in a fleet keep their cargo. Port of OpenGS's {@code UnloadPhase}.
 */
public final class UnloadPhase implements Phase {
	private final RandomGenerator random;

	/**
	 * @param random decides who settles a planet if several races bring equally many colonists
	 */
	public UnloadPhase(RandomGenerator random) {
		this.random = random;
	}

	@Override
	public void execute(GameContext context) {
		List<InOrbit> unloading = context.shipGroups().orbiting().stream()
				.filter(state -> unloads(state, context))
				.toList();

		settlers(unloading).forEach((planet, colonists) -> new NewColony(planet, most(colonists)).foundIn(context));

		unloading.stream()
				.filter(state -> !hasColonists(state) || isAtOwnPlanet(state))
				.forEach(state -> state.planet().unload(state.group().unload()));
	}

	private boolean unloads(InOrbit state, GameContext context) {
		Race race = state.group().owner();
		Cargo cargo = state.group().cargo();
		return !(cargo instanceof EmptyCargo)
				&& context.shipGroups().fleetOf(state.group()).isEmpty()
				&& (race.unloadsAutomatically() && isAtOwnPlanet(state) || context.routes().lead(race, cargo, state.planet()));
	}

	/**
	 * How many colonists each race brings to each free planet.
	 */
	private Map<Planet, Map<Race, Double>> settlers(List<InOrbit> unloading) {
		Map<Planet, Map<Race, Double>> result = new LinkedHashMap<>();
		unloading.stream()
				.filter(state -> hasColonists(state) && state.planet().owner().isEmpty())
				.forEach(state -> result.computeIfAbsent(state.planet(), planet -> new LinkedHashMap<>())
						.merge(state.group().owner(), state.group().cargo().quantity(), Double::sum));
		return result;
	}

	/**
	 * The race with the most colonists; one of them at random if several have equally many.
	 */
	private Race most(Map<Race, Double> colonists) {
		double most = Collections.max(colonists.values());
		List<Race> first = colonists.keySet().stream().filter(race -> colonists.get(race) == most).toList();
		return first.size() == 1 ? first.getFirst() : first.get(random.nextInt(first.size()));
	}

	private boolean hasColonists(InOrbit state) {
		return state.group().cargo() instanceof Colonists;
	}

	private boolean isAtOwnPlanet(InOrbit state) {
		return state.planet().owner().filter(state.group().owner()::equals).isPresent();
	}
}
