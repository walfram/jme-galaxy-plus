package galaxy.victory;

import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.Race;
import galaxy.context.Races;

import java.util.List;
import java.util.Optional;

/**
 * Decides who has won a game. Saved with the game by its name, which {@link VictoryConditions} knows.
 */
public interface VictoryCondition {

	/**
	 * The races that have won together, or none if the game goes on.
	 */
	List<Race> winners(Races races, Votes votes);

	/**
	 * The share of all votes needed to win. Empty if no share is enough.
	 */
	Optional<RequiredShare> shareNeeded();

	void serializeTo(ObjectNode target);
}
