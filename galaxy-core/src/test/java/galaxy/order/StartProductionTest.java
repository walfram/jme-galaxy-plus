package galaxy.order;

import galaxy.*;
import galaxy.context.GameContext;
import galaxy.production.*;
import galaxy.ship.ShipGroup;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertSame;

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

	private void shouldStart(Production production) {
		new StartProduction(race, planet, production).applyTo(context);

		assertSame(production, context.productions().atPlanet(planet).orElseThrow());
	}

}
