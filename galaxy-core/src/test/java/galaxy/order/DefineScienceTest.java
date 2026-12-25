package galaxy.order;

import galaxy.*;
import galaxy.context.GameContext;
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
	void should_refuse_a_name_already_in_use() {
		Race race = new Race("foo");
		Science original = new Science("science-name", Map.of(Tech.ENGINES, 1.0));
		new DefineScience(race, original).applyTo(new GameContext());

		Order duplicate = new DefineScience(race, new Science("science-name", Map.of(Tech.CARGO, 1.0)));

		assertThrows(IllegalStateException.class, () -> duplicate.applyTo(new GameContext()));
		assertEquals(original, race.sciences().findByName("science-name"));
	}

	@Test
	void should_refuse_a_blank_name() {
		Race race = new Race("foo");
		Order nameless = new DefineScience(race, new Science(" ", Map.of(Tech.ENGINES, 1.0)));

		assertThrows(IllegalArgumentException.class, () -> nameless.applyTo(new GameContext()));
		assertEquals(0, race.sciences().size());
	}

	@Test
	void should_allow_the_same_name_for_different_races() {
		Science science = new Science("science-name", Map.of(Tech.ENGINES, 1.0));
		new DefineScience(new Race("foo"), science).applyTo(new GameContext());

		assertDoesNotThrow(() -> new DefineScience(new Race("bar"), science).applyTo(new GameContext()));
	}

}
