package galaxy.context;

import galaxy.Race;
import galaxy.race.RaceId;

import java.util.Map;

/**
 * Races that all vote for a race among them.
 */
record ValidVotes(Map<RaceId, Race> races) {

	/**
	 * @throws IllegalArgumentException if a race votes for one that isn't in the game
	 */
	ValidVotes {
		for (Race voter : races.values()) {
			if (!races.containsKey(voter.votesFor())) {
				throw new IllegalArgumentException("Race %s votes for %s, which isn't in the game".formatted(
						voter.raceId().value(), voter.votesFor().value()));
			}
		}
	}
}
