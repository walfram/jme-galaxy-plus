package galaxy.plus.snapshot;

import java.util.List;
import java.util.stream.Stream;

/**
 * Ship groups in words, one line for each. Only so many are listed that they fit into the window.
 */
public record ShipGroupFacts(List<ShipGroupSnapshot> groups) {
	private static final int MOST_LINES = 20;

	public ShipGroupFacts {
		groups = List.copyOf(groups);
	}

	public List<Fact> lines() {
		if (groups.isEmpty()) {
			return List.of(new Fact("No ships here", ""));
		}
		int hidden = groups.size() - MOST_LINES;
		return Stream.concat(
				groups.stream().limit(MOST_LINES).map(this::line),
				hidden > 0 ? Stream.of(new Fact("and %d more".formatted(hidden), "")) : Stream.empty()
		).toList();
	}

	private Fact line(ShipGroupSnapshot group) {
		return new Fact(
				"%s: %d x %s".formatted(group.owner().value(), group.ships(), group.design().name()),
				group.destination().map("leaves for %s"::formatted).orElse("in orbit"));
	}
}
