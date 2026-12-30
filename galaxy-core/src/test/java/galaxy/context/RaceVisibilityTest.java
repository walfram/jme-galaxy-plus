package galaxy.context;

import galaxy.GalaxyMap;
import galaxy.Planet;
import galaxy.Race;
import galaxy.Tech;
import galaxy.planet.Coordinates;
import galaxy.planet.PlanetId;
import galaxy.planet.Resources;
import galaxy.planet.Size;
import galaxy.ship.CargoBay;
import galaxy.ship.Engines;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipType;
import galaxy.state.InOrbit;
import galaxy.state.ShipGroupState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RaceVisibilityTest {
	// 10 per turn, because half of it is cargo bay
	private static final ShipType SLOW = new ShipType("Slow", new Engines(1.0), new CargoBay(1.0));

	private final Race red = new Race("Red");
	private final Race green = new Race("Green");
	private final Planet home = planetAt(0.0);
	private final Planet foreign = planetAt(100.0);
	private final Planet free = planetAt(30.0);
	private final GameContext game = new GameContext(new GalaxyMap(1000.0), new Races(List.of(red, green)), new Planets(List.of(home, foreign, free)),
			new ShipGroups(), new Productions());
	private final RaceVisibility sight = new RaceVisibility(red, game);

	@BeforeEach
	void settle() {
		home.changeOwner(red);
		foreign.changeOwner(green);
		foreign.rename("Emerald");
	}

	@Test
	void should_know_own_planets_and_those_with_own_ships() {
		assertTrue(sight.identifies(home));
		assertFalse(sight.identifies(free));
		assertFalse(sight.identifies(foreign));
		assertEquals("#100.0", sight.nameOf(foreign));

		ShipGroup scout = orbiting(red, foreign);
		assertTrue(sight.identifies(foreign));
		assertEquals("Emerald", sight.nameOf(foreign));

		game.shipGroups().launch(scout, home);
		assertTrue(sight.identifies(foreign), "They are still there");
		game.shipGroups().enterHyperspace(scout);
		assertFalse(sight.identifies(foreign));
	}

	@Test
	void should_see_nothing_through_ships_that_were_just_given_to_the_race() {
		ShipGroup gift = orbiting(red, free);
		game.shipGroups().launch(gift, home);
		game.shipGroups().transfer(gift);

		assertFalse(sight.identifies(free));
	}

	@Test
	void should_see_foreign_ships_only_at_known_planets() {
		ShipGroup visitor = orbiting(green, home);
		orbiting(green, foreign);
		ShipGroup own = orbiting(red, home);

		assertEquals(List.of(visitor, own), sight.ships().stream().map(ShipGroupState::group).toList());
	}

	@Test
	void should_not_tell_where_foreign_ships_will_go() {
		ShipGroup visitor = orbiting(green, home);
		game.shipGroups().launch(visitor, foreign);

		assertEquals(List.of(new InOrbit(visitor, home)), sight.ships());
	}

	@Test
	void should_know_own_ships_everywhere() {
		travelling(red, home, foreign, 30.0);

		assertEquals(1, sight.ships().size());
		assertEquals(List.of(), sight.approaches());
		assertEquals(List.of(), sight.unidentified());
	}

	@Test
	void should_know_a_little_about_ships_that_come_to_own_planets() {
		travelling(green, foreign, home, 20.0);

		assertEquals(List.of(), sight.ships());
		assertEquals(List.of(), sight.unidentified());
		assertEquals(List.of(new Approach(foreign, home, new Coordinates(80.0, 0.0), 10.0, 6.0)), sight.approaches());
		assertEquals(8, sight.approaches().getFirst().turns(game.map()));
	}

	@Test
	void should_notice_other_ships_close_to_own_planets() {
		travelling(green, foreign, free, 60.0);
		travelling(green, foreign, free, 60.0);
		assertEquals(List.of(), sight.approaches());
		assertEquals(List.of(), sight.unidentified(), "40 away is too far");

		red.research(Tech.ENGINES, 0.34);
		assertEquals(List.of(new Coordinates(40.0, 0.0)), sight.unidentified());
	}

	@Test
	void should_hide_nothing_from_those_who_do_not_play() {
		travelling(green, foreign, home, 20.0);
		orbiting(green, foreign);
		Visibility full = new FullVisibility(game);

		assertEquals("Emerald", full.nameOf(foreign));
		assertEquals(2, full.ships().size());
		assertEquals(List.of(), full.approaches());
	}

	@Test
	void should_see_the_same_at_one_moment() {
		assertSameSight();

		ShipGroup scout = orbiting(red, foreign);
		orbiting(green, foreign);
		orbiting(green, home);
		orbiting(green, free);
		travelling(red, home, free, 20.0);
		travelling(green, foreign, home, 20.0);
		travelling(green, foreign, free, 60.0);
		// far enough to notice the last ones
		red.research(Tech.ENGINES, 0.34);
		assertSameSight();
		assertEquals(1, sight.now().approaches().size());
		assertEquals(1, sight.now().unidentified().size());

		game.shipGroups().launch(scout, home);
		assertSameSight();
		game.shipGroups().transfer(scout);
		assertSameSight();
	}

	@Test
	void should_not_follow_the_game_after_that_moment() {
		Visibility before = sight.now();
		orbiting(red, foreign);

		assertFalse(before.identifies(foreign));
		assertEquals(List.of(), before.ships());
		assertTrue(sight.now().identifies(foreign));
	}

	private void assertSameSight() {
		Visibility now = sight.now();
		for (Planet planet : game.planets().all()) {
			assertEquals(sight.identifies(planet), now.identifies(planet), planet.name());
			assertEquals(sight.nameOf(planet), now.nameOf(planet));
		}
		assertEquals(sight.ships(), now.ships());
		assertEquals(sight.approaches(), now.approaches());
		assertEquals(sight.unidentified(), now.unidentified());
	}

	private ShipGroup orbiting(Race owner, Planet planet) {
		ShipGroup group = new ShipGroup(owner, SLOW, 3);
		game.shipGroups().orbit(group, planet);
		return group;
	}

	private void travelling(Race owner, Planet from, Planet to, double distance) {
		ShipGroup group = orbiting(owner, from);
		game.shipGroups().launch(group, to);
		game.shipGroups().enterHyperspace(group);
		for (double gone = 0.0; gone < distance; gone += 10.0) {
			game.shipGroups().move(group, game.map());
		}
	}

	private Planet planetAt(double x) {
		return new Planet(new PlanetId(String.valueOf(x)), new Coordinates(x, 0.0), new Size(1000.0), new Resources(10.0));
	}
}
