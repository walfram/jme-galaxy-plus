package galaxy.plus.snapshot;

import galaxy.Planet;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.plus.game.GameOptions;
import galaxy.plus.game.GeneratedGame;
import galaxy.ship.Engines;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlanetRowTest {
	private final GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
	private final GameContext game = generated.start();
	private final Race red = game.races().playing().getFirst();
	private final Race green = game.races().playing().getLast();

	@Test
	void should_tell_what_an_inhabited_planet_makes() {
		visit(game.planets().ownedBy(green).getFirst());
		PlanetRow own = row(game.planets().ownedBy(red).getFirst());

		assertTrue(own.isOwn());
		assertEquals("Red", own.owner());
		assertEquals("1000.00", own.population());
		assertTrue(own.output().startsWith("Capital: +"), own.output());
		assertFalse(row(game.planets().ownedBy(green).getFirst()).isOwn());
	}

	@Test
	void should_leave_out_what_a_free_planet_has_not() {
		Planet uninhabited = game.planets().all().stream().filter(planet -> planet.owner().isEmpty()).findFirst().orElseThrow();
		visit(uninhabited);
		PlanetRow free = row(uninhabited);

		assertFalse(free.isOwn());
		assertFalse(free.size().isEmpty());
		assertEquals("", free.owner() + free.population() + free.industry() + free.output());
	}

	@Test
	void should_list_only_planets_the_player_can_see() {
		assertEquals(game.planets().ownedBy(red).stream().map(Planet::planetId).toList(),
				new GalaxySnapshot(game, generated.player()).planetRows().stream().map(PlanetRow::id).toList());
	}

	private void visit(Planet planet) {
		game.shipGroups().orbit(new ShipGroup(red, new ShipType("Drone", new Engines(1.0))), planet);
	}

	private PlanetRow row(Planet planet) {
		return new GalaxySnapshot(game, generated.player()).planetRows().stream()
				.filter(row -> row.id().equals(planet.planetId())).findFirst().orElseThrow();
	}
}
