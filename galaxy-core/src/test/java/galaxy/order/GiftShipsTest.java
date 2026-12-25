package galaxy.order;

import galaxy.Fixtures;
import galaxy.GalaxyMap;
import galaxy.Order;
import galaxy.Planet;
import galaxy.Race;
import galaxy.cargo.EmptyCargo;
import galaxy.cargo.Materials;
import galaxy.context.*;
import galaxy.phase.CombatPhase;
import galaxy.phase.StandardTurn;
import galaxy.planet.*;
import galaxy.ship.*;
import galaxy.state.*;
import galaxy.upgrade.HighestLevels;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Red gives ships to Green. Red's only planet is 30 away from the target, Green's 60, and both reach 40 far.
 */
class GiftShipsTest {

	private final Race red = new Race("Red");
	private final Race green = new Race("Green");
	private final Planet redHome = planetAt(0.0, red);
	private final Planet greenHome = planetAt(-30.0, green);
	private final Planet target = new Planet(new Coordinates(30.0, 0.0), new Size(500.0), new Resources(5.0));
	private final ShipGroups shipGroups = new ShipGroups();
	private final GameContext game = new GameContext(new GalaxyMap(1000.0), new Races(List.of(red, green)),
			new Planets(List.of(redHome, greenHome, target)), shipGroups, new Productions());
	private final ShipGroup hauler = orbiting(Fixtures.freighter(), 4, new ShipGroupId("haulers"));

	@Test
	void should_keep_ships_levels_cargo_id_and_place() {
		hauler.load(new Materials(20.0));

		ShipGroup gift = give(hauler);

		assertEquals(green, gift.owner());
		assertEquals(4, gift.groupSize());
		assertEquals(hauler.techLevels(), gift.techLevels());
		assertEquals(new Materials(20.0), gift.cargo());
		assertEquals(hauler.shipGroupId(), gift.shipGroupId());
		assertEquals(List.of(new InOrbit(gift, redHome)), shipGroups.orbiting());
		assertEquals(1, shipGroups.size());
	}

	@Test
	void only_the_new_owner_should_command_the_ships() {
		ShipGroup gift = give(hauler);

		refused(new SendShipGroup(red, hauler, redHome, target));
		refused(new GiftShipGroup(red, gift, green));
		game.give(new SendShipGroup(green, gift, redHome, greenHome));
		assertEquals(1, shipGroups.launched().size());
	}

	@Test
	void group_in_upgrade_or_hyperspace_should_stay_there() {
		ShipGroup old = new ShipGroup(red, Fixtures.freighter(), new TechLevels(0.5, 0.0, 0.5, 0.5));
		shipGroups.orbit(old, redHome);
		game.give(new UpgradeShipGroup(red, old, new HighestLevels()));
		assertEquals(new InUpgrade(give(old), redHome), shipGroups.upgrading().getFirst());

		game.give(new SendShipGroup(red, hauler, redHome, target));
		shipGroups.enterHyperspace(hauler);
		assertEquals(new InHyperspace(give(hauler), redHome, target, redHome.coordinates()), shipGroups.inHyperspace().getFirst());
	}

	@Test
	void launched_group_should_go_on_without_being_redirected() {
		game.give(new SendShipGroup(red, hauler, redHome, greenHome));

		ShipGroup gift = give(hauler);

		assertEquals(List.of(new InTransfer(gift, redHome, greenHome)), shipGroups.transferring());
		refused(new SendShipGroup(green, gift, redHome, redHome));
		refused(new UnloadShipGroup(green, gift));

		StandardTurn turn = new StandardTurn(new Random(1));
		while (!shipGroups.inHyperspace().isEmpty() || !shipGroups.transferring().isEmpty()) {
			turn.execute(game);
		}
		assertEquals(List.of(gift), shipGroups.atPlanet(greenHome));
	}

	@Test
	void launched_group_should_stay_if_the_new_owner_cannot_send_it_there() {
		game.give(new SendShipGroup(red, hauler, redHome, target));

		ShipGroup gift = give(hauler);

		assertEquals(List.of(new InOrbit(gift, redHome)), shipGroups.orbiting());
	}

	@Test
	void gift_should_be_given_on_by_the_range_of_the_latest_owner() {
		target.changeOwner(green);
		game.give(new SendShipGroup(red, hauler, redHome, target));
		ShipGroup gift = give(hauler);
		assertEquals(1, shipGroups.transferring().size());

		game.give(new GiftShipGroup(green, gift, red));
		assertEquals(red, shipGroups.transferring().getFirst().group().owner());

		// red loses its planet, so nothing is in its range any more
		game.give(new GiftShipGroup(red, current(gift), green));
		redHome.clear();
		game.give(new GiftShipGroup(green, current(gift), red));
		assertEquals(red, shipGroups.orbiting().getFirst().group().owner());
	}

	@Test
	void should_copy_the_ship_type_once() {
		ShipType type = hauler.type();
		red.shipTypes().add(type);
		ShipGroup more = orbiting(type, 1, new ShipGroupId("more"));

		assertEquals(type, give(hauler).type());
		assertEquals(type, give(more).type());

		assertEquals(1, green.shipTypes().size());
		assertTrue(green.shipTypes().contains(type));
		game.give(new RemoveShipType(red, type));
	}

	@Test
	void should_number_a_name_that_belongs_to_another_design() {
		green.shipTypes().add(new ShipType("Freighter", new Engines(1.0)));
		green.shipTypes().add(new ShipType("Freighter_2", new Engines(2.0)));
		ShipGroup more = orbiting(Fixtures.freighter(), 1, new ShipGroupId("more"));

		assertEquals(Fixtures.freighter().renamed("Freighter_3"), give(hauler).type());
		assertEquals("Freighter_3", give(more).type().name());
		assertEquals(3, green.shipTypes().size());
	}

	@Test
	void group_should_leave_its_fleet() {
		ShipGroup drones = orbiting(Fixtures.drone(), 1, new ShipGroupId("drones"));
		game.give(new JoinFleet(red, hauler, "Strike"));
		game.give(new JoinFleet(red, drones, "Strike"));

		assertEquals(Optional.empty(), shipGroups.fleetOf(give(hauler)));
		assertEquals(List.of(drones), shipGroups.fleet(red, "Strike"));
	}

	@Test
	void fleet_should_stay_together_under_a_new_name() {
		ShipGroup drones = orbiting(Fixtures.drone(), 1, new ShipGroupId("drones"));
		game.give(new JoinFleet(red, hauler, "Strike"));
		game.give(new JoinFleet(red, drones, "Strike"));
		game.give(new SendFleet(red, "Strike", greenHome));

		game.give(new GiftFleet(red, "Strike", green));

		assertFalse(shipGroups.hasFleet(red, "Strike"));
		assertEquals(List.of(current(hauler), current(drones)), shipGroups.fleet(green, "Red_Strike"));
		assertEquals(2, shipGroups.transferring().size());
	}

	@Test
	void fleet_should_stay_if_the_new_owner_cannot_send_it_there() {
		game.give(new JoinFleet(red, hauler, "Strike"));
		game.give(new SendFleet(red, "Strike", target));

		game.give(new GiftFleet(red, "Strike", green));

		assertEquals(List.of(current(hauler)), shipGroups.atPlanet(redHome));
		assertTrue(shipGroups.hasFleet(green, "Red_Strike"));
	}

	@Test
	void fleets_given_with_the_same_name_should_be_numbered() {
		for (int i = 1; i <= 3; i++) {
			ShipGroup group = orbiting(Fixtures.drone(), i, new ShipGroupId("fleet" + i));
			game.give(new JoinFleet(red, group, "Strike"));
			game.give(new GiftFleet(red, "Strike", green));
		}

		assertEquals(1, shipGroups.fleet(green, "Red_Strike").getFirst().groupSize());
		assertEquals(2, shipGroups.fleet(green, "Red_Strike_2").getFirst().groupSize());
		assertEquals(3, shipGroups.fleet(green, "Red_Strike_3").getFirst().groupSize());
	}

	@Test
	void should_refuse_impossible_gifts() {
		Race gone = new Race("Gone");
		game.give(new JoinFleet(red, hauler, "Strike"));

		refused(new GiftShipGroup(red, hauler, red));
		refused(new GiftShipGroup(red, hauler, gone));
		refused(new GiftShipGroup(green, hauler, red));
		refused(new GiftFleet(red, "Strike", red));
		refused(new GiftFleet(red, "Strike", gone));
		refused(new GiftFleet(red, "Typo", green));
		refused(new GiftFleet(green, "Strike", red));

		assertEquals(List.of(hauler), shipGroups.fleet(red, "Strike"));
		assertEquals(0, green.shipTypes().size());
	}

	@Test
	void should_refuse_a_group_that_is_gone_without_giving_its_type() {
		game.give(new ScrapShipGroup(red, hauler));

		refused(new GiftShipGroup(red, hauler, green));

		assertEquals(0, green.shipTypes().size());
	}

	@Test
	void gift_should_fight_for_its_new_owner() {
		ShipGroup guns = orbiting(Fixtures.battleship(), 20, new ShipGroupId("guns"));

		give(guns);
		new CombatPhase(new Random(1)).execute(game);

		// the freighters of the giver are at the same planet
		assertTrue(shipGroups.findById(hauler.shipGroupId()).isEmpty());
		assertEquals(20, current(guns).groupSize());
	}

	private ShipGroup give(ShipGroup group) {
		game.give(new GiftShipGroup(red, group, green));
		return current(group);
	}

	/**
	 * The group that now has this one's ID.
	 */
	private ShipGroup current(ShipGroup group) {
		return shipGroups.findById(group.shipGroupId()).orElseThrow();
	}

	private void refused(Order order) {
		assertThrows(RuntimeException.class, () -> game.give(order));
	}

	private ShipGroup orbiting(ShipType type, int ships, ShipGroupId id) {
		ShipGroup group = new ShipGroup(id, red, type, ships, type.fitted(new TechLevels()), new EmptyCargo());
		shipGroups.orbit(group, redHome);
		return group;
	}

	private Planet planetAt(double x, Race owner) {
		Planet planet = new Planet(new Coordinates(x, 0.0), new Size(1000.0), new Resources(10.0), new PopulationOf(1000.0), new IndustryOf(1000.0));
		planet.changeOwner(owner);
		return planet;
	}
}
