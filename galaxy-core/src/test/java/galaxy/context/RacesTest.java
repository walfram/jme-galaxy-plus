package galaxy.context;

import galaxy.Race;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RacesTest {
	private final Race red = new Race("red");
	private final Race green = new Race("green");

	@Test
	void should_not_be_created_with_a_vote_for_a_race_not_in_the_game() {
		red.voteFor(green);

		Exception refused = assertThrows(IllegalArgumentException.class, () -> new Races(List.of(red)));

		assertEquals("Race red votes for green, which isn't in the game", refused.getMessage());
	}

	@Test
	void should_accept_votes_for_each_other() {
		red.voteFor(green);

		assertEquals(List.of(red, green), new Races(List.of(red, green)).playing());
	}
}
