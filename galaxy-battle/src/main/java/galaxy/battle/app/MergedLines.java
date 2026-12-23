package galaxy.battle.app;

import java.util.ArrayList;
import java.util.List;

/**
 * Lines of text where identical ones in a row are printed once, with their count: {@code fire  (x12)}.
 */
final class MergedLines {
	private final List<Run> runs = new ArrayList<>();

	void add(String line) {
		if (!runs.isEmpty() && runs.getLast().line().equals(line)) {
			runs.set(runs.size() - 1, runs.getLast().longer());
		} else {
			runs.add(new Run(line, 1));
		}
	}

	List<String> lines() {
		return runs.stream().map(Run::text).toList();
	}

	private record Run(String line, int count) {
		Run longer() {
			return new Run(line, count + 1);
		}

		String text() {
			return count > 1 ? line + "  (x" + count + ")" : line;
		}
	}
}
