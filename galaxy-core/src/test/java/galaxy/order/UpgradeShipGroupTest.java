package galaxy.order;

import galaxy.Fixtures;
import galaxy.GalaxyMap;
import galaxy.Order;
import galaxy.Planet;
import galaxy.Race;
import galaxy.Tech;
import galaxy.cargo.Materials;
import galaxy.context.GameContext;
import galaxy.context.Planets;
import galaxy.context.Productions;
import galaxy.context.Races;
import galaxy.context.ShipGroups;
import galaxy.phase.StandardTurn;
import galaxy.production.MaterialsProduction;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipType;
import galaxy.ship.TechLevels;
import galaxy.upgrade.ChosenLevel;
import galaxy.upgrade.HighestLevel;
import galaxy.upgrade.HighestLevels;
import galaxy.upgrade.UpgradeTarget;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The planet has an effort of 1000. A gunship has engines, weapons and shields of 4, 3 and 4 mass, so
 * raising all of them from 1 to 2 costs 11 / 2 * 10 = 55.
 */
class UpgradeShipGroupTest {

	private static final double PRECISION = 1e-9;

	private final Race race = new Race("Red");
	private final Race other = new Race("Blue");
	private final Planet planet = Fixtures.developedPlanet(race);
	private final Planet otherPlanet = Fixtures.developedPlanet(other);
	private final ShipGroups shipGroups = new ShipGroups();
	private final GameContext game = new GameContext(new GalaxyMap(1000.0), new Races(List.of(race, other)),
			new Planets(List.of(planet, otherPlanet)), shipGroups, new Productions());

	@BeforeEach
	void setup() {
		for (Tech tech : Tech.values()) {
			race.research(tech, 1.0);
		}
		race.shipTypes().add(Fixtures.gunship());
	}

	@Test
	void should_upgrade_all_techs() {
		ShipGroup group = orbiting(Fixtures.gunship(), 10);

		upgrade(group, new HighestLevels());

		// gunships have no cargo bay, but these were given a cargo level when made, and keep it
		assertEquals(new TechLevels(2.0, 2.0, 2.0, 1.0), group.techLevels());
		assertEquals(1000.0 - 550.0, planet.effort().value(), PRECISION);
		assertEquals(group, shipGroups.upgrading().getFirst().group());
		assertTrue(shipGroups.orbiting().isEmpty());
	}

	@Test
	void should_upgrade_one_tech() {
		ShipGroup group = orbiting(Fixtures.gunship(), 10);

		upgrade(group, new HighestLevel(Tech.WEAPONS));

		assertEquals(new TechLevels(1.0, 2.0, 1.0, 1.0), group.techLevels());
		assertEquals(1000.0 - 150.0, planet.effort().value(), PRECISION);
	}

	@Test
	void should_upgrade_to_a_chosen_level() {
		ShipGroup group = orbiting(Fixtures.gunship(), 10);

		upgrade(group, new ChosenLevel(Tech.ENGINES, 1.6));

		// 4 * 0.6 / 1.6 * 10 for each ship
		assertEquals(new TechLevels(1.6, 1.0, 1.0, 1.0), group.techLevels());
		assertEquals(1000.0 - 150.0, planet.effort().value(), PRECISION);
	}

	@Test
	void should_round_levels() {
		race.research(Tech.ENGINES, 0.004);
		ShipGroup group = orbiting(Fixtures.gunship(), 1);

		upgrade(group, new HighestLevel(Tech.ENGINES));

		assertEquals(2.0, group.techLevels().engines().value());
	}

	@Test
	void should_upgrade_partly_if_effort_is_short() {
		// the full upgrade costs 2000, twice the effort, and gives 1 / (0.5 / 1 + 0.5 / 2) = 1.33
		ShipGroup group = orbiting(Fixtures.drone(), 400);

		upgrade(group, new HighestLevel(Tech.ENGINES));

		assertEquals(1.33, group.techLevels().engines().value());
		assertEquals(1000.0 - 400 * 10.0 * 0.33 / 1.33, planet.effort().value(), PRECISION);
	}

	@Test
	void should_upgrade_the_same_group_several_times() {
		ShipGroup group = orbiting(Fixtures.gunship(), 10);

		upgrade(group, new HighestLevel(Tech.WEAPONS));
		upgrade(group, new HighestLevel(Tech.SHIELDS));

		assertEquals(new TechLevels(1.0, 2.0, 2.0, 1.0), group.techLevels());
		assertEquals(1000.0 - 150.0 - 200.0, planet.effort().value(), PRECISION);
	}

	@Test
	void groups_should_share_the_effort_of_the_planet() {
		ShipGroup first = orbiting(Fixtures.drone(), 100);
		ShipGroup second = orbiting(Fixtures.drone(), 200);

		upgrade(first, new HighestLevels());
		upgrade(second, new HighestLevels());

		// 500 for the first; the second needs 1000 and gets half
		assertEquals(2.0, first.techLevels().engines().value());
		assertEquals(1.33, second.techLevels().engines().value());
	}

	@Test
	void should_never_lower_a_level() {
		ShipGroup group = new ShipGroup(race, Fixtures.gunship(), 10, new TechLevels(3.0, 1.0, 1.0, 0.0));
		shipGroups.orbit(group, planet);

		upgrade(group, new HighestLevels());

		assertEquals(new TechLevels(3.0, 2.0, 2.0, 0.0), group.techLevels());
		assertEquals(1000.0 - 350.0, planet.effort().value(), PRECISION);
	}

	@Test
	void should_refuse_a_component_the_ships_do_not_have() {
		assertRefused(IllegalArgumentException.class, orbiting(Fixtures.drone(), 1), new HighestLevel(Tech.WEAPONS));
	}

	@Test
	void should_refuse_a_level_above_the_one_of_the_race() {
		assertRefused(IllegalArgumentException.class, orbiting(Fixtures.drone(), 1), new ChosenLevel(Tech.ENGINES, 2.01));
	}

	@Test
	void should_refuse_a_level_the_group_already_has() {
		ShipGroup group = orbiting(Fixtures.drone(), 1);

		assertRefused(IllegalStateException.class, group, new ChosenLevel(Tech.ENGINES, 1.0));
		assertRefused(IllegalStateException.class, group, new ChosenLevel(Tech.ENGINES, 0.5));
	}

	@Test
	void should_refuse_if_there_is_nothing_to_improve() {
		ShipGroup group = new ShipGroup(race, Fixtures.gunship(), 1, new TechLevels(2.0, 2.0, 2.0, 0.0));
		shipGroups.orbit(group, planet);

		assertRefused(IllegalStateException.class, group, new HighestLevels());
	}

	@Test
	void should_refuse_if_no_effort_is_left() {
		planet.spend(1000.0);

		assertRefused(IllegalStateException.class, orbiting(Fixtures.drone(), 1), new HighestLevels());
	}

	@Test
	void should_refuse_a_group_of_another_race() {
		ShipGroup group = new ShipGroup(other, Fixtures.drone());
		shipGroups.orbit(group, planet);

		assertRefused(IllegalArgumentException.class, group, new HighestLevels());
	}

	@Test
	void should_refuse_at_a_planet_of_another_race() {
		ShipGroup group = new ShipGroup(race, Fixtures.drone());
		shipGroups.orbit(group, otherPlanet);

		assertRefused(IllegalStateException.class, group, new HighestLevels());
		assertEquals(1000.0, otherPlanet.effort().value());
	}

	@Test
	void should_refuse_a_group_that_is_leaving_or_away() {
		ShipGroup group = orbiting(Fixtures.drone(), 1);

		shipGroups.launch(group, otherPlanet);
		assertRefused(IllegalStateException.class, group, new HighestLevels());

		shipGroups.enterHyperspace(group);
		assertRefused(IllegalStateException.class, group, new HighestLevels());
	}

	@Test
	void production_should_get_only_the_rest_of_the_effort() {
		ShipGroup group = orbiting(Fixtures.gunship(), 10);
		game.productions().start(planet, race, new MaterialsProduction(planet));
		upgrade(group, new HighestLevels());

		new StandardTurn(new Random(1)).execute(game);

		// 450 effort at 10 resources
		assertEquals(4500.0, planet.materials().quantity(), 1e-6);
		assertEquals(planet, shipGroups.findPlanet(group).orElseThrow());
		assertEquals(2.0, group.techLevels().weapons().value());
		assertEquals(1000.0, planet.effort().value());

		new StandardTurn(new Random(1)).execute(game);

		assertEquals(14500.0, planet.materials().quantity(), 1e-6);
	}

	@Test
	void should_not_defend_the_planet_while_in_upgrade() {
		ShipGroup defender = orbiting(Fixtures.gunship(), 10);
		upgrade(defender, new HighestLevels());
		ShipGroup attacker = new ShipGroup(other, Fixtures.gunship());
		shipGroups.orbit(attacker, planet);

		new StandardTurn(new Random(1)).execute(game);

		assertTrue(game.battles().all().isEmpty());
		assertEquals(1, game.bombings().all().size());
		assertEquals(10, defender.groupSize());
		assertEquals(planet, shipGroups.findPlanet(defender).orElseThrow());
	}

	@Test
	void should_load_more_cargo_after_an_upgrade_of_the_same_turn() {
		ShipGroup group = orbiting(Fixtures.hauler(), 1);
		planet.unloadMaterials(new Materials(5.0));
		upgrade(group, new HighestLevel(Tech.CARGO));

		new LoadShipGroup(race, group, new Materials(2.0)).applyTo(game);

		assertEquals(2.0, group.cargo().quantity());
	}

	private void upgrade(ShipGroup group, UpgradeTarget target) {
		new UpgradeShipGroup(race, group, target).applyTo(game);
	}

	private ShipGroup orbiting(ShipType type, int size) {
		ShipGroup group = new ShipGroup(race, type, size);
		shipGroups.orbit(group, planet);
		return group;
	}

	/**
	 * A refused order changes nothing.
	 */
	private void assertRefused(Class<? extends Exception> expected, ShipGroup group, UpgradeTarget target) {
		TechLevels levels = group.techLevels();
		double effort = planet.effort().value();
		Order order = new UpgradeShipGroup(race, group, target);

		assertThrows(expected, () -> order.applyTo(game));

		assertEquals(levels, group.techLevels());
		assertEquals(effort, planet.effort().value());
		assertTrue(shipGroups.upgrading().isEmpty());
	}
}
