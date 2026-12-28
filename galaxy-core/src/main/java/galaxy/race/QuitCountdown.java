package galaxy.race;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import common.JsonNumber;
import galaxy.GalaxyConstants;

/**
 * How long a race stays in the game if its player gives no more orders.
 *
 * @param turnsLeft  turns the race can still play; below 0 it has to leave
 * @param quitting   whether the player asked to quit, rather than just being silent
 */
public record QuitCountdown(int turnsLeft, boolean quitting) {

	/**
	 * For a race that hasn't given any order yet.
	 */
	public QuitCountdown() {
		this(GalaxyConstants.TURNS_WITHOUT_FIRST_ORDER, false);
	}

	/**
	 * Games saved before races could quit have no countdown, so it starts now.
	 */
	public QuitCountdown(JsonNode race) {
		this(
				new JsonNumber(race, "turnsUntilQuit").wholeOr(GalaxyConstants.TURNS_WITHOUT_FIRST_ORDER),
				race.path("quitting").asBoolean()
		);
	}

	/**
	 * The player is there: the count starts again, and an earlier request to quit no longer holds.
	 */
	public QuitCountdown afterOrder() {
		return new QuitCountdown(GalaxyConstants.TURNS_WITHOUT_ORDERS, false);
	}

	/**
	 * The player is there, but has given no order: the count starts again, unless the player asked to quit.
	 */
	public QuitCountdown afterSignOfLife() {
		return quitting ? this : afterOrder();
	}

	public QuitCountdown afterRequest() {
		return new QuitCountdown(GalaxyConstants.TURNS_BEFORE_QUITTING, true);
	}

	public QuitCountdown afterTurn() {
		return new QuitCountdown(turnsLeft - 1, quitting);
	}

	public boolean isOver() {
		return turnsLeft < 0;
	}

	public void serializeTo(ObjectNode target) {
		target.put("turnsUntilQuit", turnsLeft);
		target.put("quitting", quitting);
	}
}
