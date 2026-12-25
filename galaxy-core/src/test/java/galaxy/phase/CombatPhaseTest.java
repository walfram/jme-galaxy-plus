package galaxy.phase;

import galaxy.Diplomacy;
import galaxy.Fixtures;
import galaxy.GalaxyMap;
import galaxy.Phase;
import galaxy.Planet;
import galaxy.Race;
import galaxy.battle.report.BattleReport;
import galaxy.cargo.Cargo;
import galaxy.cargo.Colonists;
import galaxy.cargo.EmptyCargo;
import galaxy.context.GameContext;
import galaxy.context.PlanetBattle;
import galaxy.context.Planets;
import galaxy.context.Productions;
import galaxy.context.Races;
import galaxy.context.ShipGroups;
import galaxy.order.SendShipGroup;
import galaxy.planet.Coordinates;
import galaxy.planet.Resources;
import galaxy.planet.Size;
import galaxy.ship.CargoBay;
import galaxy.ship.Engines;
import galaxy.ship.Shields;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipGroupId;
import galaxy.ship.ShipType;
import galaxy.ship.TechLevels;
import galaxy.ship.Weapons;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.random.RandomGenerator;

import static org.junit.jupiter.api.Assertions.*;

class CombatPhaseTest {

	private static final long SEED = 1337;

	private final Race red = new Race("Red");
	private final Race green = new Race("Green");
	private final Race blue = new Race("Blue");
	private final Planet planet = planetAt(0.0);
	private final Planet nearby = planetAt(5.0);
	private final ShipGroups shipGroups = new ShipGroups();
	private final GameContext game = new GameContext(new GalaxyMap(1000.0), new Races(List.of(red, green, blue)),
			new Planets(List.of(planet, nearby)), shipGroups, new Productions());

	private final Phase combat = new CombatPhase(new Random(SEED));

	@Test
	void should_destroy_an_unarmed_enemy_and_keep_the_report() {
		ShipGroup destroyers = orbiting(red, Fixtures.destroyer(), 1, planet);
		orbiting(green, Fixtures.drone(), 2, planet);

		combat.execute(game);

		assertEquals(List.of(destroyers), shipGroups.atPlanet(planet));
		assertEquals(1, shipGroups.size());
		PlanetBattle battle = game.battles().all().getFirst();
		assertEquals(planet, battle.planet());
		assertEquals(List.of("Red"), battle.report().winners());
		assertEquals(List.of(battle), game.battles().at(planet));
		assertEquals(List.of(), game.battles().at(nearby));
	}

	@Test
	void damaged_group_should_stay_with_the_ships_and_cargo_left() {
		ShipGroup damaged = orbiting(red, armedHauler(), 10, planet, new Colonists(50.0));
		orbiting(green, armedHauler(), 5, planet);

		combat.execute(game);

		BattleReport report = game.battles().all().getFirst().report();
		int left = (int) report.shipsLeft("Red");
		assertTrue(left > 0 && left < 10, "the test needs a damaged group, but %d of 10 are left".formatted(left));
		assertEquals(left, damaged.groupSize());
		assertEquals(5.0 * left, damaged.cargo().quantity(), 1e-9);
		assertTrue(shipGroups.atPlanet(planet).contains(damaged));
	}

	@Test
	void should_not_fight_at_peace() {
		red.declarePeaceTo(green);
		green.declarePeaceTo(red);
		orbiting(red, Fixtures.destroyer(), 1, planet);
		orbiting(green, Fixtures.destroyer(), 1, planet);

		assertNoBattle();
	}

	@Test
	void guard_should_attack_at_its_own_planet() {
		guardMeetsPeacefulDrone();
		planet.changeOwner(red);

		combat.execute(game);

		assertEquals(List.of("Red"), game.battles().at(planet).getFirst().report().winners());
	}

	@Test
	void guard_should_not_attack_at_a_planet_of_the_other_race() {
		guardMeetsPeacefulDrone();
		planet.changeOwner(green);

		assertNoBattle();
	}

	@Test
	void guard_should_not_attack_at_a_free_planet() {
		guardMeetsPeacefulDrone();

		assertNoBattle();
	}

	@Test
	void guard_should_fire_back_away_from_home() {
		red.declare(Diplomacy.GUARD, green);
		orbiting(red, Fixtures.destroyer(), 1, planet);
		orbiting(green, Fixtures.fighter(), 1, planet);

		combat.execute(game);

		BattleReport report = game.battles().all().getFirst().report();
		assertEquals(List.of("Green"), report.sides().getLast().enemies());
		assertEquals(List.of("Green", "Red"), report.fighters());
	}

	@Test
	void should_not_fight_alone() {
		orbiting(red, Fixtures.destroyer(), 1, planet);
		orbiting(red, Fixtures.drone(), 1, planet);

		assertNoBattle();
	}

	@Test
	void should_not_fight_at_different_planets() {
		orbiting(red, Fixtures.destroyer(), 1, planet);
		orbiting(green, Fixtures.drone(), 1, nearby);

		assertNoBattle();
	}

	@Test
	void should_not_fight_when_nobody_can_hurt_anybody() {
		orbiting(red, Fixtures.drone(), 1, planet);
		orbiting(green, Fixtures.drone(), 1, planet);

		assertNoBattle();
	}

	@Test
	void groups_not_in_orbit_should_not_fight() {
		orbiting(red, Fixtures.destroyer(), 1, planet);
		ShipGroup launched = orbiting(green, Fixtures.drone(), 1, planet);
		ShipGroup travelling = orbiting(green, Fixtures.drone(), 1, planet);
		ShipGroup upgrading = orbiting(green, Fixtures.drone(), 1, planet);
		shipGroups.launch(launched, nearby);
		shipGroups.launch(travelling, nearby);
		shipGroups.enterHyperspace(travelling);
		shipGroups.upgrade(upgrading);

		assertNoBattle();
	}

	@Test
	void groups_not_in_orbit_should_survive_a_battle_of_their_race() {
		orbiting(red, Fixtures.destroyer(), 1, planet);
		orbiting(green, Fixtures.drone(), 1, planet);
		ShipGroup upgrading = orbiting(green, Fixtures.drone(), 1, planet);
		shipGroups.upgrade(upgrading);

		combat.execute(game);

		assertEquals(1, game.battles().all().size());
		assertEquals(upgrading, shipGroups.upgrading().getFirst().group());
		assertEquals(2, shipGroups.size());
	}

	@Test
	void owner_without_ships_should_be_a_witness() {
		planet.changeOwner(blue);
		orbiting(red, Fixtures.destroyer(), 1, planet);
		orbiting(green, Fixtures.drone(), 1, planet);

		combat.execute(game);

		assertEquals(List.of("Blue"), game.battles().all().getFirst().report().witnesses());
	}

	@Test
	void same_seed_should_give_the_same_battle() {
		assertEquals(battleOfNewGame(SEED).volleys(), battleOfNewGame(SEED).volleys());
		assertNotEquals(battleOfNewGame(SEED).volleys(), battleOfNewGame(SEED + 1).volleys());
	}

	@Test
	void arriving_group_should_fight_in_the_same_turn() {
		ShipGroup destroyer = orbiting(red, Fixtures.destroyer(), 1, planet);
		orbiting(green, Fixtures.drone(), 1, nearby);
		planet.changeOwner(red);
		new SendShipGroup(red, destroyer, planet, nearby).applyTo(game);

		new StandardTurn(new Random(SEED)).execute(game);

		assertEquals(List.of(destroyer), shipGroups.atPlanet(nearby));
		assertEquals(1, game.battles().at(nearby).size());
	}

	@Test
	void launched_group_should_escape_the_battle_before_departure() {
		orbiting(red, Fixtures.destroyer(), 1, planet);
		ShipGroup drone = orbiting(green, Fixtures.drone(), 1, planet);
		planet.changeOwner(green);
		new SendShipGroup(green, drone, planet, nearby).applyTo(game);

		new StandardTurn(new Random(SEED)).execute(game);

		assertEquals(List.of(drone), shipGroups.atPlanet(nearby));
		assertEquals(List.of(), game.battles().all());
	}

	@Test
	void group_should_fight_if_its_launch_was_cancelled() {
		orbiting(red, Fixtures.destroyer(), 1, planet);
		ShipGroup drone = orbiting(green, Fixtures.drone(), 1, planet);
		planet.changeOwner(green);
		new SendShipGroup(green, drone, planet, nearby).applyTo(game);
		new SendShipGroup(green, drone, planet, planet).applyTo(game);

		new StandardTurn(new Random(SEED)).execute(game);

		assertEquals(1, game.battles().at(planet).size());
		assertFalse(shipGroups.atPlanet(planet).contains(drone));
	}

	@Test
	void battles_should_belong_to_the_turn_being_run() {
		orbiting(red, Fixtures.destroyer(), 1, planet);
		orbiting(green, Fixtures.drone(), 1, planet);
		List<Integer> turnsOfBattles = new ArrayList<>();
		// each battle asks for a seed
		RandomGenerator random = () -> {
			turnsOfBattles.add(game.turn().number());
			return SEED;
		};

		new StandardTurn(random).execute(game);

		assertEquals(List.of(1), turnsOfBattles);
	}

	@Test
	void next_turn_should_forget_the_battles() {
		orbiting(red, Fixtures.destroyer(), 1, planet);
		orbiting(green, Fixtures.drone(), 1, planet);
		Phase turn = new StandardTurn(new Random(SEED));

		turn.execute(game);
		assertEquals(1, game.battles().all().size());

		turn.execute(game);
		assertEquals(List.of(), game.battles().all());
	}

	private void guardMeetsPeacefulDrone() {
		red.declare(Diplomacy.GUARD, green);
		green.declarePeaceTo(red);
		orbiting(red, Fixtures.destroyer(), 1, planet);
		orbiting(green, Fixtures.drone(), 1, planet);
	}

	private void assertNoBattle() {
		int before = shipGroups.size();

		combat.execute(game);

		assertEquals(before, shipGroups.size());
		assertEquals(List.of(), game.battles().all());
	}

	private BattleReport battleOfNewGame(long seed) {
		ShipGroups groups = new ShipGroups();
		groups.orbit(new ShipGroup(red, armedHauler(), 10), planet);
		groups.orbit(new ShipGroup(green, armedHauler(), 10), planet);
		GameContext newGame = Fixtures.context(groups);
		new CombatPhase(new Random(seed)).execute(newGame);
		return newGame.battles().all().getFirst().report();
	}

	private ShipGroup orbiting(Race owner, ShipType type, int size, Planet planet) {
		return orbiting(owner, type, size, planet, new EmptyCargo());
	}

	private ShipGroup orbiting(Race owner, ShipType type, int size, Planet planet, Cargo cargo) {
		ShipGroup group = new ShipGroup(new ShipGroupId(), owner, type, size, new TechLevels(), cargo);
		shipGroups.orbit(group, planet);
		return group;
	}

	private ShipType armedHauler() {
		return new ShipType("hauler", new Engines(10.0), new Weapons(1, 5.0), new Shields(5.0), new CargoBay(10.0));
	}

	private Planet planetAt(double x) {
		return new Planet(new Coordinates(x, 0.0), new Size(1000.0), new Resources(10.0));
	}

}
