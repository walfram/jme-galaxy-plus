package galaxy.order;

import galaxy.Fixtures;
import galaxy.GalaxyMap;
import galaxy.Order;
import galaxy.Planet;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.context.Planets;
import galaxy.context.Productions;
import galaxy.context.Races;
import galaxy.context.ShipGroups;
import galaxy.planet.Coordinates;
import galaxy.planet.Resources;
import galaxy.planet.Size;
import galaxy.ship.ShipGroup;
import galaxy.ship.TechLevels;
import galaxy.state.InOrbit;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The race has only its home planet, and can send ships 40 away from it.
 */
class SendShipGroupTest {

	private final Race race = new Race("foo");
	private final Planet home = Fixtures.developedPlanet(race);
	private final Planet near = planetAt(41.0);
	private final Planet far = planetAt(141.0);

	@Test
	void should_send_ship_group() {
		ShipGroup shipGroup = new ShipGroup(race, Fixtures.hauler());
		GameContext context = orbiting(shipGroup, home);

		assertEquals(1, context.shipGroups().orbiting().size());

		Order order = new SendShipGroup(race, shipGroup, home, near);
		assertDoesNotThrow(() -> order.applyTo(context));

		assertEquals(0, context.shipGroups().orbiting().size());
		assertEquals(1, context.shipGroups().launched().size());
	}

	@Test
	void should_not_send_from_a_planet_the_group_does_not_orbit() {
		shouldRefuse(new ShipGroup(race, Fixtures.hauler()), home, near, near);
	}

	@Test
	void should_not_send_ships_without_engines() {
		shouldRefuse(new ShipGroup(race, Fixtures.spaceGun()), home, home, near);
	}

	@Test
	void should_not_send_out_of_range() {
		shouldRefuse(new ShipGroup(race, Fixtures.hauler()), home, home, far);
	}

	@Test
	void engines_of_the_ships_should_not_extend_the_range() {
		shouldRefuse(new ShipGroup(race, Fixtures.hauler(), new TechLevels(10.0, 1.0, 1.0, 1.0)), home, home, far);
	}

	@Test
	void should_not_measure_from_where_the_group_is() {
		shouldRefuse(new ShipGroup(race, Fixtures.hauler()), far, far, planetAt(142.0));
	}

	@Test
	void should_return_home_from_any_distance() {
		ShipGroup shipGroup = new ShipGroup(race, Fixtures.hauler());
		GameContext context = orbiting(shipGroup, far);

		new SendShipGroup(race, shipGroup, far, home).applyTo(context);

		assertEquals(home, context.shipGroups().launched().getFirst().destination());
	}

	@Test
	void should_stay_in_orbit_when_sent_to_the_same_planet() {
		ShipGroup shipGroup = new ShipGroup(race, Fixtures.hauler());
		GameContext context = orbiting(shipGroup, home);

		new SendShipGroup(race, shipGroup, home, home).applyTo(context);

		assertEquals(home, context.shipGroups().findPlanet(shipGroup).orElseThrow());
	}

	private void shouldRefuse(ShipGroup shipGroup, Planet orbited, Planet origin, Planet destination) {
		GameContext context = orbiting(shipGroup, orbited);

		Order order = new SendShipGroup(race, shipGroup, origin, destination);

		assertThrows(IllegalStateException.class, () -> order.applyTo(context));
		assertEquals(orbited, context.shipGroups().findPlanet(shipGroup).orElseThrow());
	}

	private GameContext orbiting(ShipGroup shipGroup, Planet planet) {
		return new GameContext(new GalaxyMap(1000.0), new Races(List.of(race)), new Planets(List.of(home, near, far)),
				new ShipGroups(Map.of(shipGroup, new InOrbit(shipGroup, planet))), new Productions());
	}

	/**
	 * Home is at 1.
	 */
	private Planet planetAt(double x) {
		return new Planet(new Coordinates(x, 2.0), new Size(1000.0), new Resources(10.0));
	}

}
