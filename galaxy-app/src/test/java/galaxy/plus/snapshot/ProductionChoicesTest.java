package galaxy.plus.snapshot;

import galaxy.Planet;
import galaxy.Product;
import galaxy.Race;
import galaxy.Tech;
import galaxy.context.GameContext;
import galaxy.order.StartProduction;
import galaxy.plus.game.GeneratedGame;
import galaxy.plus.menu.GameOptions;
import galaxy.production.PlanetFactory;
import galaxy.ship.Engines;
import galaxy.ship.ShipType;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ProductionChoicesTest {
	private final GameContext game = new GeneratedGame(new GameOptions(2, 5), 1).start();
	private final Race red = game.races().playing().getFirst();
	private final Planet home = game.planets().ownedBy(red).getFirst();

	@Test
	void should_say_how_much_the_planet_would_make() {
		ShipType mice = new ShipType("Mice", new Engines(1.0));

		assertEquals("Capital: +19.80", new PlanetOutput(new Product.CapitalGoods(), 19.8).text());
		assertEquals("Research cargo: +0.20", new PlanetOutput(new Product.TechLevelsOf(Tech.CARGO), 0.2).text());
		assertEquals("Mice: 9.50 ships", new PlanetOutput(new Product.ShipsOf(mice), 9.5).text());
		assertEquals("Mice: 0.99 ships", new PlanetOutput(new Product.ShipsOf(mice), 0.999).text());
	}

	@Test
	void should_mark_the_current_production() {
		assertEquals(Optional.of(0), new ProductionChoices(game, home).position());

		game.give(new StartProduction(red, home, new PlanetFactory(home, game.shipGroups()).productionOf(new Product.RawMaterials())));

		assertEquals(Optional.of(1), new ProductionChoices(game, home).position());
	}

	@Test
	void should_have_no_position_when_nothing_is_made() {
		assertEquals(Optional.empty(), new ProductionChoices(List.of(), Optional.empty()).position());
		assertEquals(Optional.empty(), new ProductionChoices(List.of(), Optional.of(new Product.CapitalGoods())).position());
	}

	@Test
	void should_count_the_unfinished_ship() {
		// too heavy for one turn
		ShipType station = new ShipType("Station", new Engines(150.0));
		red.shipTypes().add(station);
		game.give(new StartProduction(red, home, new PlanetFactory(home, game.shipGroups()).productionOf(new Product.ShipsOf(station))));
		double fresh = new ProductionChoices(game, home).outputs().getLast().amount();

		game.productions().produce();

		assertEquals(2 * fresh, new ProductionChoices(game, home).outputs().getLast().amount(), 1e-6);
	}
}
