package galaxy.victory;

import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.Race;
import galaxy.context.Races;

import java.util.List;

/**
 * Nobody wins, however strong. For trying things out, or playing alone.
 */
public final class NoVictory implements VictoryCondition {
	public static final String NAME = "none";

	@Override
	public List<Race> winners(Races races, Votes votes) {
		return List.of();
	}

	@Override
	public void serializeTo(ObjectNode target) {
		target.put("condition", NAME);
	}
}
