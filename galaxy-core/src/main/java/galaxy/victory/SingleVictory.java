package galaxy.victory;

import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.Race;
import galaxy.context.Races;

import java.util.List;
import java.util.Optional;

/**
 * One race wins if it has enough votes of its own. It must vote for itself. Port of OpenGS's
 * {@code SoleVictory}.
 */
public final class SingleVictory implements VictoryCondition {
	public static final String NAME = "single";

	private final RequiredShare share;

	public SingleVictory(RequiredShare share) {
		this.share = share;
	}

	@Override
	public List<Race> winners(Races races, Votes votes) {
		double total = votes.total();
		return races.playing().stream()
				.filter(race -> race.votesFor().equals(race.raceId()))
				.filter(race -> share.isExceededBy(votes.of(race), total))
				.limit(1)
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
