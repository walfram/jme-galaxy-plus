package galaxy.plus.snapshot;

import galaxy.Planet;
import galaxy.Race;
import galaxy.cargo.Colonists;
import galaxy.cargo.EmptyCargo;
import galaxy.cargo.Materials;
import galaxy.context.GameContext;
import galaxy.order.SetRoute;
import galaxy.plus.game.GameOptions;
import galaxy.plus.game.GeneratedGame;
import galaxy.ship.Engines;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipType;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlanetRoutesTest {
	private final GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
	private final GameContext game = generated.start();
	private final Race red = game.races().playing().getFirst();
	private final Race green = game.races().playing().getLast();
	private final Planet home = game.planets().ownedBy(red).getFirst();
	private final Planet other = game.planets().ownedBy(red).getLast();
	private final Planet enemy = game.planets().ownedBy(green).getFirst();

	@Test
	void should_have_a_line_for_everything_a_planet_can_send() {
		game.give(new SetRoute(red, home, new Colonists(), other));
		game.give(new SetRoute(red, home, new EmptyCargo(), other));
		game.give(new SetRoute(red, other, new Materials(), home));

		PlanetRoutes routes = routes();

		assertEquals(List.of(Freight.values()), routes.lines().stream().map(PlanetRoutes.Line::freight).toList());
		assertEquals(List.of(Optional.of(other.name()), Optional.empty(), Optional.empty(), Optional.of(other.name())),
				routes.lines().stream().map(PlanetRoutes.Line::destination).toList());
		assertTrue(routes.note().startsWith("Every turn"));
	}

	@Test
	void should_say_that_a_route_waits() {
		game.give(new SetRoute(red, home, new Materials(), enemy));

		assertEquals("Planet #%s is too far away for now, so the route there waits.".formatted(enemy.name()), routes().note());
	}

	@Test
	void should_keep_the_routes_of_others_secret() {
		game.give(new SetRoute(green, enemy, new Materials(), home));

		assertEquals(List.of(), galaxy().routes());
	}

	@Test
	void should_tell_what_each_planet_would_be_as_a_destination() {
		Mission near = mission(Freight.MATERIALS);
		assertEquals("Cargo route: Materials", near.title());
		assertEquals("The route starts here", near.target(home.planetId()).text());
		assertEquals("Planet %s is within reach".formatted(other.name()), near.target(other.planetId()).text());
		assertTrue(near.reachable().contains(other.planetId()));
		assertFalse(near.reachable().contains(enemy.planetId()));
		assertTrue(near.target(enemy.planetId()).text().contains("would wait"));

		// as if Green had taken it
		other.changeOwner(green);
		assertEquals("Planet #%s is within reach".formatted(other.name()), mission(Freight.CAPITAL).target(other.planetId()).text(), "The player can't see it any more");

		game.shipGroups().orbit(new ShipGroup(red, new ShipType("Drone", new Engines(1.0))), other);
		assertEquals(List.of(
				"Planet %s belongs to Green. Your colonists can't live there.",
				"Planet %s belongs to Green, who would get the goods.",
				"Planet %s belongs to Green, who would get the goods.",
				"Planet %s belongs to Green"
		), Stream.of(Freight.values()).map(freight -> mission(freight).target(other.planetId()).text().replace(other.name(), "%s")).toList());
	}

	private Mission mission(Freight freight) {
		return new RoutePlan(game, red, home, freight).mission();
	}

	private PlanetRoutes routes() {
		return new PlanetRoutes(galaxy(), home.planetId());
	}

	private GalaxySnapshot galaxy() {
		return new GalaxySnapshot(game, generated.player());
	}
}
