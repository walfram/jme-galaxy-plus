package galaxy.order;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.Fixtures;
import galaxy.GalaxyMap;
import galaxy.Order;
import galaxy.Planet;
import galaxy.Race;
import galaxy.Tech;
import galaxy.context.GameContext;
import galaxy.context.Planets;
import galaxy.context.Productions;
import galaxy.context.Races;
import galaxy.context.ShipGroups;
import galaxy.phase.StandardTurn;
import galaxy.planet.Coordinates;
import galaxy.planet.Resources;
import galaxy.planet.Size;
import galaxy.ship.ShipGroup;
import galaxy.ship.TechLevels;
import galaxy.state.*;
import galaxy.upgrade.HighestLevels;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Random;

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

	@Test
	void should_change_the_destination_until_the_turn_runs() {
		ShipGroup shipGroup = new ShipGroup(race, Fixtures.hauler());
		Planet alsoNear = planetAt(21.0);
		GameContext context = orbiting(shipGroup, home);

		new SendShipGroup(race, shipGroup, home, near).applyTo(context);
		new SendShipGroup(race, shipGroup, home, alsoNear).applyTo(context);
		assertEquals(List.of(new Launched(shipGroup, home, alsoNear)), context.shipGroups().launched());

		new SendShipGroup(race, shipGroup, home, near).applyTo(context);
		assertEquals(List.of(new Launched(shipGroup, home, near)), context.shipGroups().launched());
	}

	@Test
	void should_cancel_the_launch_when_sent_back() {
		ShipGroup shipGroup = new ShipGroup(race, Fixtures.hauler());
		race.research(Tech.ENGINES, 0.1);
		GameContext context = orbiting(shipGroup, home);

		new SendShipGroup(race, shipGroup, home, near).applyTo(context);
		new SendShipGroup(race, shipGroup, home, home).applyTo(context);

		assertEquals(List.of(new InOrbit(shipGroup, home)), context.shipGroups().orbiting());
		assertDoesNotThrow(() -> new UpgradeShipGroup(race, shipGroup, new HighestLevels()).applyTo(context));
	}

	@Test
	void refused_change_should_keep_the_destination() {
		ShipGroup shipGroup = new ShipGroup(race, Fixtures.hauler());
		Launched launched = new Launched(shipGroup, home, near);

		shouldRefuse(launched, new SendShipGroup(race, shipGroup, home, far));
		shouldRefuse(launched, new SendShipGroup(race, shipGroup, near, home));
		shouldRefuse(launched, new SendShipGroup(new Race("bar"), shipGroup, home, home));
	}

	@Test
	void should_not_cancel_a_launch_from_a_planet_out_of_range() {
		ShipGroup shipGroup = new ShipGroup(race, Fixtures.hauler());

		shouldRefuse(new Launched(shipGroup, far, home), new SendShipGroup(race, shipGroup, far, far));
	}

	@Test
	void should_not_send_a_group_in_upgrade_transfer_or_hyperspace() {
		ShipGroup shipGroup = new ShipGroup(race, Fixtures.hauler());

		shouldRefuse(new InUpgrade(shipGroup, home), new SendShipGroup(race, shipGroup, home, near));
		shouldRefuse(new InTransfer(shipGroup, home, near), new SendShipGroup(race, shipGroup, home, home));
		shouldRefuse(new InHyperspace(shipGroup, home, near, home.coordinates()), new SendShipGroup(race, shipGroup, home, home));
	}

	@Test
	void should_arrive_only_at_the_last_destination() {
		ShipGroup shipGroup = new ShipGroup(race, Fixtures.drone());
		Planet close = planetAt(11.0);
		Planet alsoClose = planetAt(-9.0);
		GameContext context = orbiting(shipGroup, home);
		new SendShipGroup(race, shipGroup, home, close).applyTo(context);
		new SendShipGroup(race, shipGroup, home, alsoClose).applyTo(context);

		new StandardTurn(new Random(1)).execute(context);

		assertEquals(List.of(new InOrbit(shipGroup, alsoClose)), context.shipGroups().orbiting());
	}

	private void shouldRefuse(ShipGroupState state, Order order) {
		GameContext context = game(state);
		ObjectNode before = saved(context);

		assertThrows(RuntimeException.class, () -> order.applyTo(context));

		assertEquals(before, saved(context));
	}

	private ObjectNode saved(GameContext context) {
		ObjectNode json = JsonNodeFactory.instance.objectNode();
		context.serializeTo(json);
		return json;
	}

	private void shouldRefuse(ShipGroup shipGroup, Planet orbited, Planet origin, Planet destination) {
		GameContext context = orbiting(shipGroup, orbited);

		Order order = new SendShipGroup(race, shipGroup, origin, destination);

		assertThrows(IllegalStateException.class, () -> order.applyTo(context));
		assertEquals(orbited, context.shipGroups().findPlanet(shipGroup).orElseThrow());
	}

	private GameContext orbiting(ShipGroup shipGroup, Planet planet) {
		return game(new InOrbit(shipGroup, planet));
	}

	private GameContext game(ShipGroupState state) {
		return new GameContext(new GalaxyMap(1000.0), new Races(List.of(race)), new Planets(List.of(home, near, far)),
				new ShipGroups(Map.of(state.group(), state)), new Productions());
	}

	/**
	 * Home is at 1.
	 */
	private Planet planetAt(double x) {
		return new Planet(new Coordinates(x, 2.0), new Size(1000.0), new Resources(10.0));
	}

}
