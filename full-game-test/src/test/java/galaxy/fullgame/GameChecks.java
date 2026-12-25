package galaxy.fullgame;

import galaxy.GalaxyConstants;
import galaxy.Planet;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.ship.ShipGroup;
import galaxy.state.ShipGroupState;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What must hold in every game after every turn.
 */
final class GameChecks {
	private static final double TOLERANCE = 1e-6;

	private final GameContext game;

	GameChecks(GameContext game) {
		this.game = game;
	}

	void verify() {
		List<Race> playing = game.races().playing();
		new WholeMap(game).planets().forEach(planet -> verify(planet, playing));

		List<ShipGroupState> states = new WholeMap(game).ships();
		require(states.size() == game.shipGroups().size(), "every ship group is in one state");

		Set<Object> ids = new HashSet<>();
		Map<Object, ShipGroupState> fleets = new HashMap<>();
		for (ShipGroupState state : states) {
			ShipGroup group = state.group();
			require(ids.add(group.shipGroupId()), "%s has its own ID".formatted(group));
			verify(group, playing);
			game.shipGroups().fleetOf(group).ifPresent(name -> {
				ShipGroupState first = fleets.computeIfAbsent(List.of(group.owner(), name), fleet -> state);
				require(first.isSamePlaceAs(state), "fleet %s is together".formatted(name));
			});
		}
	}

	private void verify(Planet planet, List<Race> playing) {
		String name = "planet " + planet.planetId().value();
		planet.owner().ifPresent(owner -> require(playing.contains(owner), name + " belongs to a race in the game"));
		for (double value : List.of(planet.size().value(), planet.population().value(), planet.colonists().quantity(),
				planet.industry().value(), planet.capital().quantity(), planet.materials().quantity(), planet.effort().value())) {
			requireAmount(value, name);
		}
		require(planet.population().value() <= planet.size().value(), name + " isn't overcrowded");
		require(planet.industry().value() <= planet.population().value(), name + " has people for its industry");
		if (planet.owner().isEmpty()) {
			require(planet.population().value() == 0.0, name + " has no people without an owner");
			require(game.productions().atPlanet(planet).isEmpty(), name + " makes nothing without an owner");
			require(game.routes().from(planet).isEmpty(), name + " has no routes without an owner");
		} else {
			require(planet.population().value() > 0.0, name + " has people");
		}
	}

	private void verify(ShipGroup group, List<Race> playing) {
		require(playing.contains(group.owner()), group + " belongs to a race in the game");
		require(group.owner().shipTypes().contains(group.type()), group + " has a type its race knows");
		require(group.groupSize() > 0, group + " has ships");
		requireAmount(group.cargo().quantity(), group.toString());
		double allowance = GalaxyConstants.CARGO_ALLOWANCE * group.groupSize();
		require(group.cargo().quantity() <= group.cargoCapacity() + allowance, group + " isn't overloaded");
		for (double value : List.of(group.speed(), group.attackValue(), group.defenceValue(), group.mass())) {
			requireAmount(value, group.toString());
		}
	}

	private void requireAmount(double value, String what) {
		require(Double.isFinite(value) && value >= -TOLERANCE, "%s has no invalid number, but %s".formatted(what, value));
	}

	private void require(boolean holds, String rule) {
		assertTrue(holds, () -> "Expected that " + rule);
	}
}
