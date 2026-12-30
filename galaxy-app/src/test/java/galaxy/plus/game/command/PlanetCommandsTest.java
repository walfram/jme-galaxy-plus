package galaxy.plus.game.command;

import galaxy.Product;
import galaxy.planet.PlanetId;
import galaxy.plus.snapshot.Freight;
import galaxy.plus.snapshot.PlanetOutput;
import galaxy.plus.snapshot.PlanetRoutes;
import galaxy.plus.snapshot.ProductionChoices;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlanetCommandsTest {
	private final PlayerShipyard yard = new PlayerShipyard();
	private final PlayerTurn turn = yard.turn();
	private final PlanetCommands planets = new PlanetCommands(turn);
	private final PlanetId home = yard.homeId();
	private final PlanetId colony = yard.colony().planetId();
	private final PlanetId foreign = turn.game().planets().ownedBy(yard.green()).getFirst().planetId();

	@Test
	void should_make_something_else_only_once() {
		Product other = somethingElse();

		assertTrue(planets.produce(home, other));
		assertEquals(Optional.of(other), choices(home).orElseThrow().current());
		Optional<String> order = turn.lastOrder();
		assertEquals(Optional.of("production of planet " + yard.home().name()), order);

		assertFalse(planets.produce(home, other), "It makes this already");
		turn.undo();
		assertEquals(Optional.empty(), turn.lastOrder(), "There was only one order");
	}

	@Test
	void should_offer_nothing_at_planets_of_others() {
		assertEquals(Optional.empty(), choices(foreign));
		// at the start all planets make the same, so this is new to the foreign one too
		Product other = somethingElse();
		assertThrows(IllegalStateException.class, () -> planets.produce(foreign, other));
		assertEquals(Optional.empty(), turn.lastOrder());
	}

	@Test
	void should_rename_only_planets_of_the_player() {
		assertEquals(Optional.empty(), planets.rename(home, " Earth "));
		assertEquals("Earth", yard.home().name());
		assertEquals(Optional.of("renaming planet Earth"), turn.lastOrder());

		assertTrue(planets.rename(home, " ").isPresent());
		assertTrue(planets.rename(foreign, "Mars").isPresent());
		assertEquals(Optional.of("renaming planet Earth"), turn.lastOrder());
	}

	@Test
	void should_set_and_end_a_route() {
		assertEquals("Cargo route: Materials", planets.route(home, Freight.MATERIALS).title());

		assertEquals(Optional.empty(), planets.setRoute(home, Freight.MATERIALS, colony));
		assertEquals(List.of(Freight.MATERIALS), routes());

		assertEquals(Optional.empty(), planets.endRoute(home, Freight.MATERIALS));
		assertEquals(List.of(), routes());
		assertEquals(Optional.of("ending route: Materials"), turn.lastOrder());
	}

	@Test
	void should_refuse_a_route_that_goes_nowhere() {
		assertTrue(planets.setRoute(home, Freight.MATERIALS, home).orElseThrow().startsWith("Choose another planet"));
		assertTrue(planets.setRoute(foreign, Freight.MATERIALS, home).isPresent());

		assertEquals(Optional.empty(), turn.lastOrder());
	}

	/**
	 * What the home planet could make, but doesn't.
	 */
	private Product somethingElse() {
		ProductionChoices choices = choices(home).orElseThrow();
		return choices.outputs().stream().map(PlanetOutput::product)
				.filter(product -> choices.current().filter(product::equals).isEmpty())
				.findFirst().orElseThrow();
	}

	private Optional<ProductionChoices> choices(PlanetId id) {
		return planets.choices(turn.galaxy(), id);
	}

	/**
	 * What has a destination.
	 */
	private List<Freight> routes() {
		return new PlanetRoutes(turn.galaxy(), home).lines().stream().filter(line -> line.destination().isPresent()).map(PlanetRoutes.Line::freight).toList();
	}
}
