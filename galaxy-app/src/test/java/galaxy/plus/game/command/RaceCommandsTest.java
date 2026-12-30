package galaxy.plus.game.command;

import galaxy.Science;
import galaxy.plus.snapshot.Policy;
import galaxy.plus.snapshot.draft.ScienceDraft;
import galaxy.race.RaceId;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RaceCommandsTest {
	private final PlayerShipyard yard = new PlayerShipyard();
	private final PlayerTurn turn = yard.turn();
	private final RaceCommands race = new RaceCommands(turn);
	private final RaceId green = yard.green().raceId();

	@Test
	void should_add_and_remove_a_science() {
		ScienceDraft draft = new ScienceDraft().named("Mix");

		assertEquals(Optional.empty(), race.define(draft));
		assertEquals(List.of("Mix"), sciences());
		assertTrue(race.define(draft).isPresent(), "The name is taken");
		assertTrue(race.define(new ScienceDraft()).isPresent(), "It has no name");
		assertEquals(Optional.of("creating science Mix"), turn.lastOrder());

		assertEquals(Optional.empty(), race.remove(draft.science()));
		assertEquals(List.of(), sciences());
	}

	@Test
	void should_change_only_how_the_player_treats_the_other() {
		Policy before = Policy.of(yard.green().statusWith(turn.race()));

		race.declare(green, Policy.PEACE);

		assertEquals(Policy.PEACE, Policy.of(turn.race().statusWith(yard.green())));
		assertEquals(before, Policy.of(yard.green().statusWith(turn.race())));
		assertEquals(Optional.of("Green: Peace"), turn.lastOrder());
	}

	@Test
	void should_give_the_votes_to_another_race_and_back() {
		RaceId own = turn.race().raceId();

		race.voteFor(green);
		assertEquals(green, turn.race().votesFor());
		assertEquals(Optional.of("voting for Green"), turn.lastOrder());

		race.voteFor(own);
		assertEquals(own, turn.race().votesFor());
	}

	private List<String> sciences() {
		return turn.race().sciences().all().stream().map(Science::name).toList();
	}
}
