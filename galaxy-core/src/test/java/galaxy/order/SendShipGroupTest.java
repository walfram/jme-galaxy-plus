package galaxy.order;

import galaxy.Fixtures;
import galaxy.Order;
import galaxy.Planet;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.context.ShipGroups;
import galaxy.ship.ShipGroup;
import galaxy.state.InOrbit;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SendShipGroupTest {

	private final Race race = new Race("foo");
	private final Planet home = Fixtures.developedPlanet(race);

	@Test
	void should_send_ship_group() {
		ShipGroup shipGroup = new ShipGroup(race, Fixtures.hauler());

		Planet origin = Fixtures.developedPlanet(race);
		Planet destination = Fixtures.emptyPlanet();

		GameContext context = Fixtures.context(new ShipGroups(Map.of(shipGroup, new InOrbit(shipGroup, origin))));

		assertEquals(1, context.shipGroups().orbiting().size());

		Order order = new SendShipGroup(race, shipGroup, origin, destination);
		assertDoesNotThrow(() -> order.applyTo(context));

		assertEquals(0, context.shipGroups().orbiting().size());
		assertEquals(1, context.shipGroups().launched().size());
	}

	@Test
	void should_not_send_from_a_planet_the_group_does_not_orbit() {
		shouldRefuse(new ShipGroup(race, Fixtures.hauler()), Fixtures.developedPlanet(race));
	}

	@Test
	void should_not_send_ships_without_engines() {
		shouldRefuse(new ShipGroup(race, Fixtures.spaceGun()), home);
	}

	@Test
	void should_stay_in_orbit_when_sent_to_the_same_planet() {
		ShipGroup shipGroup = new ShipGroup(race, Fixtures.hauler());
		GameContext context = orbitingHome(shipGroup);

		new SendShipGroup(race, shipGroup, home, home).applyTo(context);

		assertEquals(home, context.shipGroups().findPlanet(shipGroup).orElseThrow());
	}

	private void shouldRefuse(ShipGroup shipGroup, Planet origin) {
		GameContext context = orbitingHome(shipGroup);

		Order order = new SendShipGroup(race, shipGroup, origin, Fixtures.emptyPlanet());

		assertThrows(IllegalStateException.class, () -> order.applyTo(context));
		assertEquals(home, context.shipGroups().findPlanet(shipGroup).orElseThrow());
	}

	private GameContext orbitingHome(ShipGroup shipGroup) {
		return Fixtures.context(new ShipGroups(Map.of(shipGroup, new InOrbit(shipGroup, home))));
	}

}
