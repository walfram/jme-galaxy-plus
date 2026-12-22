package galaxy.battle.app;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A plain-text table with a header row, columns padded to their widest cell.
 */
final class TextTable {
	enum Align {LEFT, RIGHT}

	private static final String INDENT = "  ";
	private static final String GAP = "  ";

	private final List<String> headers = new ArrayList<>();
	private final List<Align> aligns = new ArrayList<>();
	private final List<List<String>> rows = new ArrayList<>();

	TextTable column(String header, Align align) {
		headers.add(header);
		aligns.add(align);
		return this;
	}

	TextTable row(Object... cells) {
		if (cells.length != headers.size()) {
			throw new IllegalArgumentException("Expected %d cells, got %d".formatted(headers.size(), cells.length));
		}
		rows.add(Arrays.stream(cells).map(String::valueOf).toList());
		return this;
	}

	List<String> lines() {
		int[] widths = new int[headers.size()];
		for (int i = 0; i < widths.length; i++) {
			widths[i] = headers.get(i).length();
			for (List<String> row : rows) {
				widths[i] = Math.max(widths[i], row.get(i).length());
			}
		}
		List<String> lines = new ArrayList<>(rows.size() + 1);
		lines.add(line(headers, widths));
		for (List<String> row : rows) {
			lines.add(line(row, widths));
		}
		return lines;
	}

	private String line(List<String> cells, int[] widths) {
		StringBuilder line = new StringBuilder(INDENT);
		for (int i = 0; i < cells.size(); i++) {
			if (i > 0) {
				line.append(GAP);
			}
			String cell = cells.get(i);
			String padding = " ".repeat(widths[i] - cell.length());
			line.append(aligns.get(i) == Align.RIGHT ? padding + cell : cell + padding);
		}
		return line.toString().stripTrailing();
	}
}
