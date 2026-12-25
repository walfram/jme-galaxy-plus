package galaxy.context;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TurnCounterTest {

	@Test
	void should_count_from_zero() {
		TurnCounter turn = new TurnCounter();
		assertEquals(0, turn.number());

		turn.startNext();
		turn.startNext();
		assertEquals(2, turn.number());
	}

	@Test
	void should_refuse_a_negative_number() {
		assertThrows(IllegalArgumentException.class, () -> new TurnCounter(-1));
	}
}
