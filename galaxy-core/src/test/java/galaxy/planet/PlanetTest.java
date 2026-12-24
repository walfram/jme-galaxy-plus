package galaxy.planet;

import galaxy.Effort;
import galaxy.Planet;
import galaxy.Race;
import galaxy.bombing.BombingResult;
import galaxy.cargo.Capital;
import galaxy.cargo.Colonists;
import galaxy.cargo.Materials;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

public class PlanetTest {

	@Test
	void test_planet_equality() {
		Planet a = new Planet(new PlanetId("test"), new Coordinates(1, 2), new Size(1000.0), new Resources(10.0));
		Planet b = new Planet(new PlanetId("test"), new Coordinates(1, 2), new Size(1000.0), new Resources(10.0));

		assertEquals(a, b);
	}

	@Test
	void test_planet_owner() {
		Planet planet = new Planet(new Coordinates(1, 2), new Size(1000.0), new Resources(10.0));

		Optional<Race> before = planet.owner();
		assertFalse(before.isPresent());

		Race race = new Race("test");
		planet.changeOwner(race);

		Optional<Race> after = planet.owner();
		assertTrue(after.isPresent());

		assertEquals(race, after.get());
	}

	@Test
	void test_planet_materials() {
		Planet planet = new Planet(new Coordinates(1, 2), new Size(1000.0), new Resources(10.0));

		assertEquals(0.0, planet.materials().quantity());

		planet.unloadMaterials(new Materials(100.0));
		assertEquals(100.0, planet.materials().quantity());
	}

	@Test
	void test_planet_industry() {
		Planet planet = new Planet(new Coordinates(1, 2), new Size(1000.0), new Resources(10.0), new PopulationOf(1000.0));
		assertEquals(0.0, planet.industry().value());
		assertEquals(0.0, planet.capital().quantity());

		planet.unloadCapital(new Capital(500.0));
		assertEquals(500.0, planet.industry().value());
		assertEquals(0.0, planet.capital().quantity());

		planet.unloadCapital(new Capital(500.0));
		assertEquals(1000.0, planet.industry().value());
		assertEquals(0.0, planet.capital().quantity());

		planet.unloadCapital(new Capital(100.0));
		assertEquals(1000.0, planet.industry().value());
		assertEquals(100.0, planet.capital().quantity());
	}

	@Test
	void test_planet_population() {
		Planet planet = new Planet(new Coordinates(1, 2), new Size(1000.0), new Resources(10.0));
		assertEquals(0.0, planet.population().value());
		assertEquals(0.0, planet.colonists().quantity());

		planet.unloadColonists(new Colonists(10.0));
		assertEquals(80.0, planet.population().value());
		assertEquals(0.0, planet.colonists().quantity());

		planet.unloadColonists(new Colonists(200.0));
		double totalPopulation = 210.0 * 8;
		double expectedColonists = (totalPopulation - 1000.0) / 8.0;

		assertEquals(expectedColonists, planet.colonists().quantity());
		assertEquals(1000.0, planet.population().value());
		assertEquals(210.0 - 125.0, planet.colonists().quantity());
	}

	@Test
	void test_inhabited_planet_effort() {
		Planet planet = new Planet(
				new Coordinates(1, 2), new Size(1000.0), new Resources(1000.0), new PopulationOf(1000.0), new IndustryOf(1000.0)
		);

		Effort effort = new Effort(planet);
		assertEquals(1000.0, effort.value());
	}

	@Test
	void test_uninhabited_planet_effort() {
		Planet planet = new Planet(new Coordinates(1, 2), new Size(1000.0), new Resources(10.0));

		Effort effort = new Effort(planet);
		assertEquals(0.0, effort.value());
	}

	@Test
	void test_industry_cannot_be_greater_then_population() {
		Planet planet = new Planet(
				new Coordinates(2, 3),
				new Size(1000.0),
				new Resources(10.0),
				new PopulationOf(800.0),
				new IndustryOf(1000.0)
		);

		assertEquals(800.0, planet.industry().value());
		assertEquals(800.0, planet.population().value());
		assertEquals(200.0, planet.capital().quantity());

		planet.unloadColonists(new Colonists(200.0 / 8.0));
		assertEquals(1000.0, planet.industry().value());
		assertEquals(1000.0, planet.population().value());
		assertEquals(0.0, planet.capital().quantity());
	}

	@Test
	void should_level_up_industry() {
		Planet planet = new Planet(new Coordinates(1, 2), new Size(1000.0), new Resources(10.0));

		planet.unloadColonists(new Colonists(200.0));

		assertEquals(0.0, planet.industry().value());
		assertEquals(0.0, planet.capital().quantity());

		planet.unloadCapital(new Capital(500.0));

		assertEquals(500.0, planet.industry().value());
		assertEquals(0.0, planet.capital().quantity());

		planet.unloadCapital(new Capital(500.0));

		assertEquals(1000.0, planet.industry().value());
		assertEquals(0.0, planet.capital().quantity());

		planet.unloadCapital(new Capital(1000.0));

		assertEquals(1000.0, planet.industry().value());
		assertEquals(1000.0, planet.capital().quantity());
	}

	@Test
	void should_level_up_population() {
		Planet planet = new Planet(
				new Coordinates(1, 2),
				new Size(1000.0),
				new Resources(10.0)
		);

		assertEquals(0.0, planet.population().value());
		assertEquals(0.0, planet.colonists().quantity());

		planet.unloadColonists(new Colonists(1.0));
		assertEquals(8.0, planet.population().value());
		assertEquals(0.0, planet.colonists().quantity());

		double c = 1000.0 / 8.0;
		planet.unloadColonists(new Colonists(c));
		assertEquals(1000.0, planet.population().value());
		assertEquals(1.0, planet.colonists().quantity());
	}

	@Test
	void should_grow_population() {
		Planet planet = new Planet(
				new Coordinates(1, 2),
				new Size(1000.0),
				new Resources(10.0),
				new PopulationOf(1000.0),
				new IndustryOf(1000.0)
		);

		assertEquals(1000.0, planet.population().value());
		assertEquals(0.0, planet.colonists().quantity());

		planet.growPopulation();
		assertEquals(1000.0, planet.population().value());
		assertEquals(10.0, planet.colonists().quantity());
	}

	@Test
	void should_manufacture_from_stored_materials_when_there_are_enough() {
		Planet planet = new Planet(new Coordinates(1, 2), new Size(1000.0), new Resources(10.0), new PopulationOf(1000.0), new IndustryOf(1000.0));
		planet.unloadMaterials(new Materials(300.0));

		assertEquals(200.0, planet.manufacture(5.0));
		assertEquals(100.0, planet.materials().quantity());
	}

	@Test
	void should_mine_materials_when_stored_ones_run_out() {
		Planet planet = new Planet(new Coordinates(1, 2), new Size(1000.0), new Resources(10.0), new PopulationOf(1000.0), new IndustryOf(1000.0));
		planet.unloadMaterials(new Materials(98.0));

		assertEquals(98.0 + 510.0 * 10.0 / 51.0, planet.manufacture(5.0));
		assertEquals(0.0, planet.materials().quantity());
	}

	@Test
	void should_withdraw_materials() {
		Planet planet = new Planet(new Coordinates(1, 2), new Size(1000.0), new Resources(10.0));
		planet.unloadMaterials(new Materials(100.0));

		assertEquals(new Materials(30.0), planet.withdrawMaterials(30.0));
		assertEquals(70.0, planet.materials().quantity());
		assertThrows(IllegalArgumentException.class, () -> planet.withdrawMaterials(80.0));
		assertEquals(70.0, planet.materials().quantity());
	}

	/**
	 * Here 1.1 effort is exactly what 0.11 materials need, but 1.1 / 10 is rounded to slightly more
	 * than 0.11.
	 */
	@Test
	void should_manufacture_when_materials_exactly_match_effort() {
		Planet planet = new Planet(new Coordinates(1, 2), new Size(1000.0), new Resources(10.0), new PopulationOf(1.1), new IndustryOf(1.1));
		planet.unloadMaterials(new Materials(0.11));

		assertEquals(0.11, planet.manufacture(10.0));
		assertEquals(0.0, planet.materials().quantity());
	}

	@Test
	void bombs_should_turn_industry_into_materials() {
		Planet planet = settled(1000.0, 800.0, 500.0);

		assertEquals(BombingResult.DAMAGED, planet.bomb(200.0));

		assertEquals(600.0, planet.population().value());
		assertEquals(300.0, planet.industry().value());
		assertEquals(0.0, planet.capital().quantity());
		assertEquals(200.0, planet.materials().quantity());
		assertTrue(planet.owner().isPresent());
	}

	@Test
	void bombs_should_kill_colonists_and_population() {
		Planet planet = settled(1000.0, 1080.0, 0.0);

		assertEquals(BombingResult.DAMAGED, planet.bomb(100.0));

		assertEquals(0.0, planet.colonists().quantity());
		assertEquals(900.0, planet.population().value());
		assertEquals(0.0, planet.materials().quantity());
	}

	@Test
	void many_colonists_should_survive_more_damage_than_the_population() {
		// size 10 with 90 colonists, who carry 8 people each
		Planet planet = settled(10.0, 730.0, 0.0);

		assertEquals(BombingResult.DAMAGED, planet.bomb(50.0));

		// 50 colonists and 10 people are dead, and 320 are left
		assertEquals(10.0, planet.population().value());
		assertEquals(38.75, planet.colonists().quantity());
	}

	@Test
	void damage_equal_to_the_population_should_wipe_out_the_planet() {
		Planet planet = settled(1000.0, 500.0, 700.0);
		planet.unloadMaterials(new Materials(30.0));

		assertEquals(BombingResult.WIPED, planet.bomb(500.0));

		assertEquals(0.0, planet.population().value());
		assertEquals(0.0, planet.industry().value());
		assertEquals(0.0, planet.capital().quantity());
		assertEquals(530.0, planet.materials().quantity());
		assertEquals(Optional.empty(), planet.owner());
	}

	@Test
	void should_spend_effort_until_none_is_left() {
		Planet planet = settled(1000.0, 1000.0, 1000.0);

		planet.spend(300.0);
		assertEquals(700.0, planet.effort().value());

		planet.spend(900.0);
		assertEquals(0.0, planet.effort().value());

		planet.restoreEffort();
		assertEquals(1000.0, planet.effort().value());
	}

	@Test
	void should_make_goods_only_with_the_effort_left() {
		Planet planet = settled(1000.0, 1000.0, 1000.0);
		planet.unloadMaterials(new Materials(1000.0));
		planet.spend(600.0);

		assertEquals(40.0, planet.manufacture(10.0));
	}

	@Test
	void should_have_no_effort_if_bombs_destroy_more_than_was_left() {
		Planet planet = settled(1000.0, 1000.0, 1000.0);
		planet.spend(600.0);

		planet.bomb(500.0);

		assertEquals(0.0, planet.effort().value());
	}

	private Planet settled(double size, double population, double industry) {
		Planet planet = new Planet(new Coordinates(1, 2), new Size(size), new Resources(10.0), new PopulationOf(population), new IndustryOf(industry));
		planet.changeOwner(new Race("test"));
		return planet;
	}

}
