package galaxy.order;

import galaxy.*;
import galaxy.context.GameContext;
import galaxy.production.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StartProductionTest {

	private final Race race = new Race("foo");
	private final Planet planet = Fixtures.developedPlanet(race);
	private final GameContext context = new GameContext();
	private final Science science = new Science("engines-only", Map.of(Tech.ENGINES, 1.0));

	@BeforeEach
	void defineShipTypeAndScience() {
		race.shipTypes().add(Fixtures.drone());
		race.sciences().add(science);
	}

	@Test
	void should_start_production_ship() {
		shouldStart(new ShipGroupBuildProduction(planet, Fixtures.drone(), context.shipGroups()));
	}

	@Test
	void should_start_production_science_research() {
		shouldStart(new ResearchScienceProduction(planet, science));
	}

	@Test
	void should_start_production_tech_research() {
		shouldStart(new ResearchTechProduction(planet, Tech.ENGINES));
	}

	@Test
	void should_start_production_capital() {
		shouldStart(new CapitalProduction(planet));
	}

	@Test
	void should_start_production_materials() {
		shouldStart(new MaterialsProduction(planet));
	}

	@Test
	void should_not_start_production_on_a_planet_of_another_race() {
		shouldRefuse(Fixtures.developedPlanet(new Race("bar")));
	}

	@Test
	void should_not_start_production_on_a_free_planet() {
		shouldRefuse(Fixtures.emptyPlanet());
	}

	@Test
	void should_not_start_production_made_for_another_planet() {
		Planet other = Fixtures.developedPlanet(race);

		shouldRefuseAtPlanet(new ShipGroupBuildProduction(other, Fixtures.drone(), context.shipGroups()));
		shouldRefuseAtPlanet(new ResearchScienceProduction(other, science));
		shouldRefuseAtPlanet(new ResearchTechProduction(other, Tech.ENGINES));
		shouldRefuseAtPlanet(new CapitalProduction(other));
		shouldRefuseAtPlanet(new MaterialsProduction(other));
	}

	@Test
	void should_not_build_a_ship_type_the_race_has_not_defined() {
		shouldRefuseAtPlanet(new ShipGroupBuildProduction(planet, Fixtures.cruiser(), context.shipGroups()));
		// same name as the defined drone, but another design
		shouldRefuseAtPlanet(new ShipGroupBuildProduction(planet, Fixtures.droneMk2(), context.shipGroups()));
	}

	@Test
	void should_not_research_a_science_the_race_has_not_defined() {
		shouldRefuseAtPlanet(new ResearchScienceProduction(planet, new Science("cargo-only", Map.of(Tech.CARGO, 1.0))));
		shouldRefuseAtPlanet(new ResearchScienceProduction(planet, new Science("engines-only", Map.of(Tech.CARGO, 1.0))));
	}

	@Test
	void should_keep_the_previous_production_when_refused() {
		Production previous = new CapitalProduction(planet);
		shouldStart(previous);

		Order order = new StartProduction(race, planet, new ShipGroupBuildProduction(planet, Fixtures.cruiser(), context.shipGroups()));

		assertThrows(IllegalArgumentException.class, () -> order.applyTo(context));
		assertSame(previous, context.productions().atPlanet(planet).orElseThrow());
	}

	private void shouldRefuseAtPlanet(Production production) {
		Order order = new StartProduction(race, planet, production);

		assertThrows(IllegalArgumentException.class, () -> order.applyTo(context));
		assertTrue(context.productions().atPlanet(planet).isEmpty());
	}

	private void shouldRefuse(Planet target) {
		Order order = new StartProduction(race, target, new CapitalProduction(target));

		assertThrows(IllegalStateException.class, () -> order.applyTo(context));
		assertTrue(context.productions().atPlanet(target).isEmpty());
	}

	private void shouldStart(Production production) {
		new StartProduction(race, planet, production).applyTo(context);

		assertSame(production, context.productions().atPlanet(planet).orElseThrow());
	}

}
