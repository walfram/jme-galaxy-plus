package galaxy.plus.snapshot;

import galaxy.Planet;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.plus.game.GeneratedGame;
import galaxy.plus.menu.GameOptions;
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
		PlanetRow own = row(game.planets().ownedBy(red).getFirst());

		assertTrue(own.isOwn());
		assertEquals("Red", own.owner());
		assertEquals("1000.00", own.population());
		assertTrue(own.output().startsWith("Capital: +"), own.output());
		assertFalse(row(game.planets().ownedBy(green).getFirst()).isOwn());
	}

	@Test
	void should_leave_out_what_a_free_planet_has_not() {
		PlanetRow free = row(game.planets().all().stream().filter(planet -> planet.owner().isEmpty()).findFirst().orElseThrow());

		assertFalse(free.isOwn());
		assertFalse(free.size().isEmpty());
		assertEquals("", free.owner() + free.population() + free.industry() + free.output());
	}

	private PlanetRow row(Planet planet) {
		return new GalaxySnapshot(game, generated.player()).planetRows().stream()
				.filter(row -> row.id().equals(planet.planetId())).findFirst().orElseThrow();
	}
}
