package galaxy.victory;

import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.Race;
import galaxy.context.Races;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * An alliance wins together if it has enough votes. It is a ring of races that vote for each other, such as
 * A for B, B for C and C for A. A race that votes for itself is an alliance of one. Port of OpenGS's
 * {@code AllianceVictory}.
 */
public final class AllianceVictory implements VictoryCondition {
	public static final String NAME = "alliance";

	private final RequiredShare share;

	public AllianceVictory(RequiredShare share) {
		this.share = share;
	}

	@Override
	public List<Race> winners(Races races, Votes votes) {
		double total = votes.total();
		return races.playing().stream()
				.map(race -> alliance(race, races))
				.filter(alliance -> share.isExceededBy(votes.of(alliance), total))
				.findFirst()
				.orElse(List.of());
	}

	/**
	 * The ring the race is part of, or nobody if following the votes doesn't lead back to it.
	 */
	private List<Race> alliance(Race race, Races races) {
		List<Race> members = new ArrayList<>();
		Race next = race;
		while (!members.contains(next)) {
			members.add(next);
			next = races.raceById(next.votesFor());
		}
		return next.equals(race) ? members : List.of();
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
