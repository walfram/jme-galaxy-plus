package galaxy.plus.snapshot;

import galaxy.Diplomacy;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.context.Victory;
import galaxy.order.DiplomacyChange;
import galaxy.order.VoteFor;
import galaxy.plus.game.GameOptions;
import galaxy.plus.game.GeneratedGame;
import galaxy.victory.AllianceVictory;
import galaxy.victory.NoVictory;
import galaxy.victory.RequiredShare;
import galaxy.victory.VictoryCondition;
import galaxy.victory.Votes;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DiplomacyFactsTest {
	private final GeneratedGame generated = new GeneratedGame(new GameOptions(3, 5), 1);
	private final GameContext game = generated.start();
	private final Race red = game.races().playing().getFirst();
	private final Race green = game.races().playing().get(1);

	@Test
	void should_start_at_war_with_own_votes() {
		assertEquals(List.of("", "War", "War"), facts().races().stream().map(RaceSnapshot::treatment).toList());
		assertEquals(List.of(true, false, false), facts().races().stream().map(RaceSnapshot::isVotedFor).toList());
		assertTrue(facts().vote().startsWith("Your votes are your own"));
	}

	@Test
	void should_count_votes_given_to_a_race() {
		Votes votes = new Votes(game.races(), game.planets());

		game.give(new VoteFor(red, green));

		RaceSnapshot own = race(red);
		RaceSnapshot other = race(green);
		assertEquals(votes.of(red), own.votes());
		assertEquals(0.0, own.votesReceived());
		assertEquals(votes.of(red) + votes.of(green), other.votesReceived(), 1e-9);
		assertTrue(facts().vote().startsWith("Your votes go to Green."));
		assertFalse(facts().canVoteFor(Optional.of(other)));
		assertTrue(facts().canVoteFor(Optional.of(own)), "They can be taken back");
	}

	@Test
	void should_tell_the_share_of_votes_needed_in_this_game() {
		assertEquals("Your votes are your own. You win with more than 66.7% of all votes.", facts().vote());
		assertEquals("Your votes are your own. You win with more than 50.0% of all votes.", vote(new AllianceVictory(new RequiredShare(0.5))));
		assertEquals("Your votes are your own.", vote(new NoVictory()));

		game.give(new VoteFor(red, green));
		assertEquals("Your votes go to Green. You can only win if its votes come back to you, from Green itself or through others. "
				+ "Together you then need more than 50.0% of all votes.", vote(new AllianceVictory(new RequiredShare(0.5))));
	}

	@Test
	void should_offer_what_would_change_something() {
		game.give(new DiplomacyChange(red, green, Diplomacy.GUARD));

		assertEquals(List.of(Policy.WAR, Policy.PEACE), offered(Optional.of(race(green))));
		assertEquals(List.of(), offered(Optional.of(race(red))));
		assertEquals(List.of(), offered(Optional.empty()));
		assertEquals("Your ships attack Green only at your own planets. Green decides by itself how it treats you.", facts().advice(Optional.of(race(green))));
	}

	@Test
	void should_not_tell_how_others_treat_the_player() {
		RaceSnapshot before = race(green);

		game.give(new DiplomacyChange(green, red, Diplomacy.PEACE));

		assertEquals(before, race(green));
	}

	@Test
	void should_offer_nothing_when_the_player_is_out() {
		game.races().remove(red);

		assertEquals(2, facts().races().size());
		assertEquals(List.of(), offered(Optional.of(race(green))));
		assertFalse(facts().canVoteFor(Optional.of(race(green))));
		assertEquals("", facts().vote());
	}

	private String vote(VictoryCondition condition) {
		GameContext other = new GameContext(game.map(), game.races(), game.planets(), game.shipGroups(), game.productions(), game.turn(), new Victory(condition));
		return new DiplomacyFacts(new GalaxySnapshot(other, generated.player())).vote();
	}

	private List<Policy> offered(Optional<RaceSnapshot> chosen) {
		return Stream.of(Policy.values()).filter(policy -> facts().canDeclare(policy, chosen)).toList();
	}

	private RaceSnapshot race(Race race) {
		return facts().race(race.raceId()).orElseThrow();
	}

	private DiplomacyFacts facts() {
		return new DiplomacyFacts(new GalaxySnapshot(game, generated.player()));
	}
}
