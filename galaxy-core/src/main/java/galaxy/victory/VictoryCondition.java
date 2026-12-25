package galaxy.victory;

import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.Race;
import galaxy.context.Races;

import java.util.List;

/**
 * Decides who has won a game. Saved with the game by its name, which {@link VictoryConditions} knows.
 */
public interface VictoryCondition {

	/**
	 * The races that have won together, or none if the game goes on.
	 */
	List<Race> winners(Races races, Votes votes);

	void serializeTo(ObjectNode target);
}
