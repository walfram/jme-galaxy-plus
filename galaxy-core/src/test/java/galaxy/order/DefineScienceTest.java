package galaxy.order;

import galaxy.*;
import galaxy.context.GameContext;
import galaxy.production.ResearchScienceProduction;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class DefineScienceTest {

	@Test
	void should_define_science() {
		Race race = new Race("foo");

		Science science = new Science(
				"science-name",
				Map.of(
						Tech.ENGINES, 0.25,
						Tech.WEAPONS, 0.25,
						Tech.SHIELDS, 0.25,
						Tech.CARGO, 0.25
				)
		);

		assertEquals(0, race.sciences().size());

		Order order = new DefineScience(race, science);
		order.applyTo(new GameContext());

		assertEquals(1, race.sciences().size());
	}

	@Test
	@Disabled("not sure it is really needed")
	void should_define_science_with_same_name_if_no_science_research_exists() {
		Race race = new Race("foo");
		Science science = new Science("science-name", Map.of());

		Production production = new ResearchScienceProduction(science);
		Planet planet = Fixtures.developedPlanet(race);

		GameContext researching = new GameContext();
		researching.productions().start(planet, race, production);

		Order order = new DefineScience(race, science);
		assertThrows(IllegalStateException.class, () -> order.applyTo(researching));

		assertDoesNotThrow(() -> order.applyTo(new GameContext()));
	}

}
