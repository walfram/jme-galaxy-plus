package galaxy.order;

import galaxy.GalaxyMap;
import galaxy.Planet;
import galaxy.Race;
import galaxy.bombing.BombingResult;
import galaxy.context.*;
import galaxy.planet.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class NamePlanetTest {

	private final Race red = new Race("Red");
	private final Race green = new Race("Green");
	private final Planet home = planet("1");
	private final Planet colony = planet("2");
	private final Planet foreign = planet("3");
	private final Planet empty = planet("4");
	private final GameContext game = new GameContext(new GalaxyMap(100.0), new Races(List.of(red, green)),
			new Planets(List.of(home, colony, foreign, empty)), new ShipGroups(), new Productions());

	NamePlanetTest() {
		home.changeOwner(red);
		colony.changeOwner(red);
		foreign.changeOwner(green);
	}

	@Test
	void should_name_a_planet_again_and_again() {
		name(home, "Terra");
		assertTrue(home.isNamed("Terra"));

		name(home, "New Terra");
		assertTrue(home.isNamed("New Terra"));

		name(colony, "Terra");
		assertTrue(colony.isNamed("Terra"));
	}

	@Test
	void should_drop_spaces_around_the_name() {
		name(home, "  Terra ");

		assertTrue(home.isNamed("Terra"));
		refused(red, colony, " Terra");
	}

	@Test
	void names_should_differ_by_case() {
		name(home, "Terra");
		name(colony, "terra");

		assertTrue(colony.isNamed("terra"));
	}

	@Test
	void should_go_back_to_its_own_number() {
		name(home, "Terra");
		refused(red, colony, "1");

		name(home, "1");

		assertTrue(home.isNamed("1"));
	}

	@ParameterizedTest
	@ValueSource(strings = {"", "  ", "1", "2", "3", "4", "Emerald"})
	void should_refuse_a_blank_or_used_name(String name) {
		game.give(new NamePlanet(green, foreign, "Emerald"));

		refused(red, home, name);

		assertTrue(home.isNamed("1"));
	}

	@Test
	void should_refuse_planets_of_others() {
		refused(red, foreign, "Terra");
		refused(red, empty, "Terra");

		assertTrue(foreign.isNamed("3"));
		assertTrue(empty.isNamed("4"));
	}

	@Test
	void should_keep_the_name_when_the_owner_changes_or_is_gone() {
		name(home, "Terra");

		home.changeOwner(green);
		assertTrue(home.isNamed("Terra"));

		assertEquals(BombingResult.WIPED, home.bomb(1_000_000.0));
		assertTrue(home.isNamed("Terra"));
	}

	private void name(Planet planet, String name) {
		game.give(new NamePlanet(red, planet, name));
	}

	private void refused(Race race, Planet planet, String name) {
		assertThrows(RuntimeException.class, () -> game.give(new NamePlanet(race, planet, name)));
	}

	private Planet planet(String number) {
		return new Planet(new PlanetId(number), new Coordinates(0.0, 0.0), new Size(100.0), new Resources(1.0), new PopulationOf(100.0), new IndustryOf());
	}
}
