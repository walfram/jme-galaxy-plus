package galaxy.victory;

import galaxy.Planet;
import galaxy.Race;
import galaxy.cargo.Colonists;
import galaxy.context.Planets;
import galaxy.context.Races;
import galaxy.planet.*;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Red has 4 votes, Green 3, Blue 2 and Yellow 1, so 10 in all.
 */
class VictoryConditionsTest {

	private final Race red = new Race("Red");
	private final Race green = new Race("Green");
	private final Race blue = new Race("Blue");
	private final Race yellow = new Race("Yellow");
	private final Races races = new Races(List.of(red, green, blue, yellow));
	private final Planet redHome = planetOf(red, 3000.0);
	private final Planets planets = new Planets(List.of(redHome, planetOf(red, 1000.0), planetOf(green, 3000.0),
			planetOf(blue, 2000.0), planetOf(yellow, 1000.0),
			new Planet(new Coordinates(0.0, 0.0), new Size(500.0), new Resources(1.0))));
	private final Votes votes = new Votes(races, planets);

	@Test
	void should_count_votes_by_population_without_colonists() {
		redHome.unloadColonists(new Colonists(100.0));

		assertEquals(4.0, votes.of(red), 1e-9);
		assertEquals(5.0, votes.of(List.of(green, blue)), 1e-9);
		assertEquals(10.0, votes.total(), 1e-9);
	}

	@Test
	void single_race_should_need_more_than_the_share() {
		assertEquals(List.of(), single(0.4).winners(races, votes));
		assertEquals(List.of(red), single(0.39).winners(races, votes));
	}

	@Test
	void single_race_should_not_win_with_votes_of_others_or_after_giving_its_own_away() {
		green.voteFor(red);
		assertEquals(List.of(), single(0.5).winners(races, votes));

		red.voteFor(green);
		assertEquals(List.of(), single(0.39).winners(races, votes));
	}

	@Test
	void race_voting_for_itself_should_win_as_an_alliance_of_one() {
		assertEquals(List.of(), alliance(0.4).winners(races, votes));
		assertEquals(List.of(red), alliance(0.39).winners(races, votes));
	}

	@Test
	void two_races_voting_for_each_other_should_win_together() {
		red.voteFor(green);
		green.voteFor(red);

		assertEquals(List.of(), alliance(0.7).winners(races, votes));
		assertEquals(List.of(red, green), alliance(0.69).winners(races, votes));
	}

	@Test
	void ring_of_three_should_win_together() {
		green.voteFor(yellow);
		yellow.voteFor(blue);
		blue.voteFor(green);

		assertEquals(List.of(), alliance(0.6).winners(races, votes));
		assertEquals(List.of(green, yellow, blue), alliance(0.59).winners(races, votes));
	}

	@Test
	void followers_of_an_alliance_should_not_belong_to_it() {
		red.voteFor(green);
		green.voteFor(blue);
		blue.voteFor(green);

		// red leads into the ring of green and blue, but nobody in it votes for red
		assertEquals(List.of(), alliance(0.5).winners(races, votes));
		assertEquals(List.of(green, blue), alliance(0.49).winners(races, votes));
	}

	@Test
	void elected_race_should_need_peace_with_its_voters() {
		green.voteFor(blue);
		yellow.voteFor(blue);
		assertEquals(List.of(), elected(0.5).winners(races, votes));

		// 2 of its own and 3 from green
		blue.declarePeaceTo(green);
		assertEquals(List.of(), elected(0.5).winners(races, votes));

		blue.declarePeaceTo(yellow);
		assertEquals(List.of(blue), elected(0.5).winners(races, votes));
	}

	@Test
	void elected_race_should_vote_for_itself() {
		green.voteFor(red);
		red.declarePeaceTo(green);
		red.voteFor(yellow);

		assertEquals(List.of(), elected(0.5).winners(races, votes));
	}

	@Test
	void nobody_should_win_without_votes_or_a_condition() {
		assertEquals(List.of(), new NoVictory().winners(races, votes));

		Votes none = new Votes(races, new Planets(List.of()));
		assertEquals(List.of(), alliance(0.5).winners(races, none));
	}

	@Test
	void should_find_conditions_by_name() {
		VictoryConditions conditions = new VictoryConditions();
		RequiredShare share = new RequiredShare(0.5);

		assertInstanceOf(AllianceVictory.class, conditions.named("alliance", share));
		assertInstanceOf(SingleVictory.class, conditions.named("single", share));
		assertInstanceOf(ElectedVictory.class, conditions.named("elected", share));
		assertInstanceOf(NoVictory.class, conditions.named("none", share));
		assertThrows(IllegalArgumentException.class, () -> conditions.named("strongest", share));
	}

	@Test
	void should_tell_the_share_needed() {
		VictoryConditions conditions = new VictoryConditions();
		RequiredShare share = new RequiredShare(0.6);

		for (String name : List.of("alliance", "single", "elected")) {
			assertEquals(Optional.of(share), conditions.named(name, share).shareNeeded());
		}
		assertEquals(Optional.empty(), conditions.named("none", share).shareNeeded());
	}

	@Test
	void should_refuse_a_share_nobody_or_everybody_can_reach() {
		for (double share : new double[]{0.0, 1.0, -0.5, 66.7, Double.NaN}) {
			assertThrows(IllegalArgumentException.class, () -> new RequiredShare(share));
		}
	}

	private VictoryCondition single(double share) {
		return new SingleVictory(new RequiredShare(share));
	}

	private VictoryCondition alliance(double share) {
		return new AllianceVictory(new RequiredShare(share));
	}

	private VictoryCondition elected(double share) {
		return new ElectedVictory(new RequiredShare(share));
	}

	private Planet planetOf(Race owner, double population) {
		Planet planet = new Planet(new Coordinates(0.0, 0.0), new Size(population), new Resources(1.0), new PopulationOf(population));
		planet.changeOwner(owner);
		return planet;
	}
}
