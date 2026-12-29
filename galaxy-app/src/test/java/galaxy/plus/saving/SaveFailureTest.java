package galaxy.plus.saving;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertTrue;

class SaveFailureTest {

	@Test
	void should_say_what_leaving_would_cost() {
		assertTrue(new SaveFailure(200, Optional.of(200)).text().endsWith("you lose the latest orders of this turn."));
		assertTrue(new SaveFailure(200, Optional.of(199)).text().endsWith("you go back to turn 199."));
		assertTrue(new SaveFailure(0, Optional.empty()).text().endsWith("you lose it."));
	}
}
