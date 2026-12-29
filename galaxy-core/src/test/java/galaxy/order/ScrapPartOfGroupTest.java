package galaxy.order;

import galaxy.Fixtures;
import galaxy.GalaxyMap;
import galaxy.Planet;
import galaxy.Race;
import galaxy.cargo.Materials;
import galaxy.context.GameContext;
import galaxy.context.Planets;
import galaxy.context.Productions;
import galaxy.context.Races;
import galaxy.context.ShipGroups;
import galaxy.ship.ShipGroup;
import galaxy.state.InOrbit;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * A freighter has a mass of 49.5.
 */
class ScrapPartOfGroupTest {
	private final Race race = new Race("Red");
	private final Race other = new Race("Green");
	private final Planet home = Fixtures.developedPlanet(race);
	private final double before = home.materials().quantity();
	private final ShipGroup group = new ShipGroup(race, Fixtures.freighter(), 5);
	private final GameContext game = new GameContext(new GalaxyMap(1000.0), new Races(List.of(race, other)), new Planets(List.of(home)),
			new ShipGroups(Map.of(group, new InOrbit(group, home))), new Productions());

	@Test
	void should_scrap_some_with_their_share_of_the_cargo() {
		group.load(new Materials(10.0));

		scrap(2);

		assertEquals(before + 2 * 49.5 + 4.0, home.materials().quantity(), 1e-9);
		assertEquals(1, game.shipGroups().size());
		assertEquals(3, group.groupSize());
		assertEquals(6.0, group.cargo().quantity(), 1e-9);
	}

	@Test
	void should_scrap_all() {
		scrap(5);

		assertEquals(before + 5 * 49.5, home.materials().quantity(), 1e-9);
		assertEquals(0, game.shipGroups().size());
	}

	@Test
	void should_refuse_without_splitting() {
		for (int wrong : List.of(0, 6)) {
			assertThrows(IllegalArgumentException.class, () -> scrap(wrong));
		}
		assertThrows(IllegalArgumentException.class, () -> game.give(new ScrapPartOfGroup(other, group, 2)));

		assertEquals(1, game.shipGroups().size());
		assertEquals(5, group.groupSize());
		assertEquals(before, home.materials().quantity());
	}

	private void scrap(int ships) {
		game.give(new ScrapPartOfGroup(race, group, ships));
	}
}
