package galaxy.race;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class QuitCountdownTest {

	@Test
	void should_end_in_the_seventh_turn_without_any_order() {
		assertEquals(7, turnsUntilOver(new QuitCountdown()));
	}

	@Test
	void should_end_in_the_eleventh_turn_after_an_order() {
		assertEquals(11, turnsUntilOver(new QuitCountdown().afterTurn().afterOrder()));
	}

	@Test
	void should_end_in_the_fourth_turn_after_a_request() {
		QuitCountdown requested = new QuitCountdown().afterRequest();

		assertEquals(4, turnsUntilOver(requested));
		assertTrue(requested.afterTurn().quitting());
	}

	@Test
	void sign_of_life_should_start_the_count_again_but_not_cancel_a_request() {
		QuitCountdown almostOver = new QuitCountdown(0, false);
		QuitCountdown requested = new QuitCountdown().afterRequest().afterTurn();

		assertEquals(new QuitCountdown().afterOrder(), almostOver.afterSignOfLife());
		assertEquals(requested, requested.afterSignOfLife());
	}

	@Test
	void another_order_should_cancel_the_request() {
		QuitCountdown cancelled = new QuitCountdown().afterRequest().afterTurn().afterOrder();

		assertFalse(cancelled.quitting());
		assertEquals(11, turnsUntilOver(cancelled));
	}

	private int turnsUntilOver(QuitCountdown countdown) {
		int turns = 0;
		while (!countdown.isOver()) {
			countdown = countdown.afterTurn();
			turns++;
		}
		return turns;
	}
}
