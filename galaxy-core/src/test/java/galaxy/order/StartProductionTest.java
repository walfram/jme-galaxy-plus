package galaxy.order;

import galaxy.*;
import galaxy.context.GameContext;
import galaxy.production.*;
import galaxy.ship.ShipGroup;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StartProductionTest {

	private final Race race = new Race("foo");
	private final Planet planet = Fixtures.developedPlanet(race);
	private final GameContext context = new GameContext();

	@Test
	void should_start_production_upgrade() {
		shouldStart(new ShipGroupUpgradeProduction(new ShipGroup(race, Fixtures.drone())));
	}

	@Test
	void should_start_production_ship() {
		shouldStart(new ShipGroupBuildProduction(planet, Fixtures.drone(), context.shipGroups()));
	}

	@Test
	void should_start_production_science_research() {
		shouldStart(new ResearchScienceProduction(new Science("engines-only", Map.of(Tech.ENGINES, 1.0))));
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
