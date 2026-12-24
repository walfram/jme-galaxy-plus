package galaxy.order;

import galaxy.*;
import galaxy.context.GameContext;
import galaxy.production.CapitalProduction;
import galaxy.production.ResearchScienceProduction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class RemoveScienceTest {

	private final Race race = new Race("foo");
	private final Race other = new Race("bar");
	private final Planet planet = Fixtures.developedPlanet(race);
	private final Science science = new Science("mix", Map.of(Tech.ENGINES, 1.0));
	private final Science sameName = new Science("mix", Map.of(Tech.CARGO, 1.0));
	private final GameContext context = new GameContext();

	@BeforeEach
	void defineScience() {
		race.sciences().add(science);
		other.sciences().add(science);
	}

	@Test
	void should_free_the_name_for_another_science() {
		remove(science);

		new DefineScience(race, sameName).applyTo(context);
		assertEquals(sameName, race.sciences().findByName("mix"));
	}

	@Test
	void should_refuse_while_it_is_being_researched() {
		new StartProduction(race, planet, new ResearchScienceProduction(planet, science)).applyTo(context);
		assertThrows(IllegalStateException.class, () -> remove(science));
		assertTrue(race.sciences().contains(science));

		new StartProduction(race, planet, new CapitalProduction(planet)).applyTo(context);
		assertDoesNotThrow(() -> remove(science));
	}

	@Test
	void should_ignore_research_of_other_races() {
		Planet foreign = Fixtures.developedPlanet(other);
		new StartProduction(other, foreign, new ResearchScienceProduction(foreign, science)).applyTo(context);

		remove(science);

		assertFalse(race.sciences().contains(science));
		assertTrue(other.sciences().contains(science));
	}

	@Test
	void should_refuse_an_unknown_science() {
		assertThrows(IllegalArgumentException.class, () -> remove(sameName));
		assertTrue(race.sciences().contains(science));
	}

	private void remove(Science removed) {
		new RemoveScience(race, removed).applyTo(context);
	}

}
