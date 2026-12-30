package galaxy.context;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import common.JsonChildren;
import galaxy.Race;
import galaxy.race.RaceId;
import galaxy.victory.NoVictory;
import galaxy.victory.RequiredShare;
import galaxy.victory.VictoryCondition;
import galaxy.victory.VictoryConditions;
import galaxy.victory.Votes;

import java.util.List;
import java.util.Optional;

/**
 * How the game can be won, whether it is over, and who has won it.
 */
public final class Victory {
	private final VictoryCondition condition;
	private boolean over;
	private List<RaceId> winners;

	public Victory(VictoryCondition condition, boolean over, List<RaceId> winners) {
		this.condition = condition;
		this.over = over;
		this.winners = List.copyOf(winners);
	}

	/**
	 * For a game that has just started.
	 */
	public Victory(VictoryCondition condition) {
		this(condition, false, List.of());
	}

	/**
	 * A game that nobody can win.
	 */
	public Victory() {
		this(new NoVictory());
	}

	public Victory(JsonNode src) {
		this(
				new VictoryConditions().saved(src),
				src.path("over").asBoolean(),
				new JsonChildren(src.path("winners"), "winners").items().map(id -> new RaceId(id.asText())).toList()
		);
	}

	/**
	 * Ends the game if somebody has won, or if no race is left. In that case nobody wins.
	 */
	public void check(Races races, Planets planets) {
		winners = condition.winners(races, new Votes(races, planets)).stream().map(Race::raceId).toList();
		over = !winners.isEmpty() || races.size() == 0;
	}

	public boolean isOver() {
		return over;
	}

	/**
	 * Empty as long as the game goes on.
	 */
	public List<RaceId> winners() {
		return winners;
	}

	/**
	 * The share of all votes needed to win. Empty if nobody can win.
	 */
	public Optional<RequiredShare> shareNeeded() {
		return condition.shareNeeded();
	}

	public void serializeTo(ObjectNode target) {
		condition.serializeTo(target);
		target.put("over", over);
		ArrayNode ids = target.putArray("winners");
		winners.forEach(winner -> ids.add(winner.value()));
	}
}
