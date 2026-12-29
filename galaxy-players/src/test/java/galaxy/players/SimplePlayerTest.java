package galaxy.players;

import galaxy.GalaxyMap;
import galaxy.Planet;
import galaxy.Race;
import galaxy.cargo.Colonists;
import galaxy.context.GameContext;
import galaxy.context.Planets;
import galaxy.context.Productions;
import galaxy.context.Races;
import galaxy.context.ShipGroups;
import galaxy.phase.StandardTurn;
import galaxy.planet.Coordinates;
import galaxy.planet.IndustryOf;
import galaxy.planet.PlanetId;
import galaxy.planet.PopulationOf;
import galaxy.planet.Resources;
import galaxy.planet.Size;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipType;
import galaxy.state.Launched;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * An automatic player only knows what its race can see. Engines of level 1 reach 40 far.
 */
class SimplePlayerTest {
	private final Designs designs = new Designs();
	private final Race red = new Race("Red");
	private final Race green = new Race("Green");
	private final Planet home = inhabited("home", 0.0);
	private final Planet free = new Planet(new PlanetId("free"), new Coordinates(30.0, 0.0), new Size(500.0), new Resources(10.0));
	private final Planet enemy = inhabited("enemy", -35.0);
	private final Planet far = inhabited("far", 200.0);
	private final GameContext game = new GameContext(new GalaxyMap(1000.0), new Races(List.of(red, green)), new Planets(List.of(home, free, enemy, far)),
			new ShipGroups(), new Productions());
	private final Player player = new SimplePlayer("Red", 5);

	@BeforeEach
	void settle() {
		home.changeOwner(red);
		enemy.changeOwner(green);
		far.changeOwner(green);
	}

	@Test
	void should_build_scouts_first() {
		player.giveOrders(game);

		assertTrue(game.productions().isBuilding(red, designs.scout()));
	}

	@Test
	void should_send_a_scout_to_each_unknown_planet_in_reach() {
		orbiting(designs.scout(), 10, home);

		player.giveOrders(game);
		assertEquals(Set.of(free, enemy), destinations(designs.scout()));
		assertFalse(game.productions().isBuilding(red, designs.scout()), "There are some left");

		player.giveOrders(game);
		assertEquals(2, game.shipGroups().launched().size(), "Others are on their way already");
	}

	@Test
	void should_leave_scouts_where_they_watch_a_planet() {
		orbiting(designs.scout(), 2, home);
		for (int turn = 1; turn <= 5; turn++) {
			player.giveOrders(game);
			new StandardTurn(new Random(turn)).execute(game);
		}

		assertEquals(1, game.shipGroups().atPlanet(free).stream().filter(group -> group.type().equals(designs.scout())).count());
	}

	@Test
	void should_settle_only_free_planets_it_can_see() {
		orbiting(designs.transport(), 1, home);
		home.unloadColonists(new Colonists(20.0));

		player.giveOrders(game);
		assertEquals(Set.of(), destinations(designs.transport()));

		orbiting(designs.scout(), 1, free);
		player.giveOrders(game);
		assertEquals(Set.of(free), destinations(designs.transport()));
	}

	@Test
	void should_attack_enemies_it_can_see() {
		orbiting(designs.scout(), 1, enemy);
		orbiting(designs.warship(), 5, home);

		player.giveOrders(game);

		assertEquals(Set.of(enemy), destinations(designs.warship()));
	}

	@Test
	void should_attack_the_nearest_unknown_planet_if_it_sees_no_enemy() {
		orbiting(designs.warship(), 5, home);

		player.giveOrders(game);

		assertEquals(Set.of(free), destinations(designs.warship()), "It can't know that nobody lives there");
	}

	private Set<Planet> destinations(ShipType type) {
		return game.shipGroups().launched().stream().filter(state -> state.group().type().equals(type)).map(Launched::destination).collect(Collectors.toSet());
	}

	private void orbiting(ShipType type, int ships, Planet planet) {
		designs.defineIn(game, red);
		game.shipGroups().orbit(new ShipGroup(red, type, ships), planet);
	}

	private Planet inhabited(String id, double x) {
		return new Planet(new PlanetId(id), new Coordinates(x, 0.0), new Size(1000.0), new Resources(10.0), new PopulationOf(1000.0), new IndustryOf(1000.0));
	}
}
