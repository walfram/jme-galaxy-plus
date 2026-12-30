package galaxy.victory;

import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.Diplomacy;
import galaxy.Race;
import galaxy.context.Races;

import java.util.List;
import java.util.Optional;

/**
 * One race wins if it has enough votes together with those given to it. It must vote for itself, and only
 * votes of races it has declared peace to count. Port of OpenGS's {@code ElectionVictory}.
 */
public final class ElectedVictory implements VictoryCondition {
	public static final String NAME = "elected";

	private final RequiredShare share;

	public ElectedVictory(RequiredShare share) {
		this.share = share;
	}

	@Override
	public List<Race> winners(Races races, Votes votes) {
		double total = votes.total();
		return races.playing().stream()
				.filter(race -> race.votesFor().equals(race.raceId()))
				.filter(race -> share.isExceededBy(votes.of(voters(race, races)), total))
				.limit(1)
				.toList();
	}

	/**
	 * The race itself is one of them.
	 */
	private List<Race> voters(Race candidate, Races races) {
		return races.playing().stream()
				.filter(race -> race.votesFor().equals(candidate.raceId()))
				.filter(race -> candidate.statusWith(race) == Diplomacy.PEACE)
				.toList();
	}

	@Override
	public Optional<RequiredShare> shareNeeded() {
		return Optional.of(share);
	}

	@Override
	public void serializeTo(ObjectNode target) {
		target.put("condition", NAME);
		share.serializeTo(target);
	}
}
