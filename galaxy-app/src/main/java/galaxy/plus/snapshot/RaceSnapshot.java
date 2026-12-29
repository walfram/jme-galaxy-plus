package galaxy.plus.snapshot;

import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.race.RaceId;
import galaxy.victory.Votes;

import java.util.Optional;

/**
 * A race that is still in the game, as the player sees it. As in OpenGS, the player doesn't learn who gave it votes, nor
 * how it treats others.
 *
 * @param votes         one for every 1000 people on its planets
 * @param votesReceived all that were given to it, also by itself
 * @param policy        how the player treats it, or empty if it is the player's own race or that has left the game
 * @param isVotedFor    whether the player's votes go to it
 */
public record RaceSnapshot(RaceId id, int planets, double votes, double votesReceived, Optional<Policy> policy, boolean isVotedFor) {

	RaceSnapshot(Race race, Optional<Race> player, GameContext game) {
		this(race, player, game, new Votes(game.races(), game.planets()));
	}

	private RaceSnapshot(Race race, Optional<Race> player, GameContext game, Votes votes) {
		this(
				race.raceId(),
				game.planets().ownedBy(race).size(),
				votes.of(race),
				votes.of(game.races().playing().stream().filter(voter -> voter.votesFor().equals(race.raceId())).toList()),
				player.filter(own -> !own.equals(race)).map(own -> Policy.of(own.statusWith(race))),
				player.filter(own -> own.votesFor().equals(race.raceId())).isPresent()
		);
	}

	/**
	 * What the player reads in a table about how they treat it.
	 */
	public String treatment() {
		return policy.map(Policy::label).orElse("");
	}
}
