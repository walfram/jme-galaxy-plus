package galaxy.plus.snapshot.report;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import common.JsonChildren;
import common.JsonNumber;

import java.util.List;

/**
 * What happened in one turn, as the player reads it.
 */
public record TurnReport(int turn, List<ReportLine> lines) {

	public TurnReport {
		lines = List.copyOf(lines);
	}

	/**
	 * Nothing is known about the turn.
	 */
	public TurnReport(int turn) {
		this(turn, List.of());
	}

	/**
	 * @throws IllegalArgumentException if something is missing or wrong
	 */
	public TurnReport(JsonNode source) {
		this(
				new JsonNumber(source, "turn").whole(),
				new JsonChildren(source.required("lines"), "lines").items().map(ReportLine::new).toList()
		);
	}

	public void serializeTo(ObjectNode target) {
		target.put("turn", turn);
		ArrayNode list = target.putArray("lines");
		lines.forEach(line -> line.serializeTo(list.addObject()));
	}

	/**
	 * Whether the player should see it without asking for it.
	 */
	public boolean isUrgent() {
		return lines.stream().anyMatch(line -> line.importance() == ReportLine.Importance.URGENT);
	}
}
