package galaxy.plus.snapshot;

import galaxy.Planet;
import galaxy.Product;
import galaxy.Race;
import galaxy.Science;
import galaxy.Tech;
import galaxy.context.GameContext;
import galaxy.order.StartProduction;
import galaxy.plus.game.GeneratedGame;
import galaxy.plus.menu.GameOptions;
import galaxy.production.PlanetFactory;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScienceRowTest {
	private final Science mix = new Science("Mix", Map.of(Tech.ENGINES, 1.0, Tech.CARGO, 2.0));

	@Test
	void should_tell_the_share_of_each_tech() {
		ScienceRow row = new ScienceRow(mix, 0);

		assertEquals("33.3%", row.share(Tech.ENGINES));
		assertEquals("66.7%", row.share(Tech.CARGO));
		assertEquals("0.0%", row.share(Tech.WEAPONS));
	}

	@Test
	void should_count_only_the_players_planets_that_research_it() {
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race red = game.races().playing().getFirst();
		Race green = game.races().playing().getLast();
		red.sciences().add(mix);
		green.sciences().add(mix);
		research(green, game);

		assertEquals(List.of(new ScienceRow(mix, 0)), new GalaxySnapshot(game, red.raceId()).sciences());
		assertTrue(new ScienceRow(mix, 0).canBeRemoved());

		research(red, game);

		assertEquals(List.of(new ScienceRow(mix, 1)), new GalaxySnapshot(game, red.raceId()).sciences());
		assertFalse(new ScienceRow(mix, 1).canBeRemoved());
	}

	private void research(Race race, GameContext game) {
		Planet planet = game.planets().ownedBy(race).getFirst();
		game.give(new StartProduction(race, planet, new PlanetFactory(planet, game.shipGroups()).productionOf(new Product.LevelsOf(mix))));
	}
}
