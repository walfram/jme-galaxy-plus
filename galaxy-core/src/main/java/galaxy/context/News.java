package galaxy.context;

import galaxy.news.TurnEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * What happened in the last turn, in that order. Orders take effect between two turns, for example when colonists are
 * unloaded. What they cause belongs to the turn that is played next.
 */
public final class News {
	private final List<TurnEvent> coming = new ArrayList<>();
	private List<TurnEvent> latest = List.of();

	public void add(TurnEvent event) {
		coming.add(event);
	}

	/**
	 * The turn ends: its news replace those of the turn before.
	 */
	public void publish() {
		latest = List.copyOf(coming);
		coming.clear();
	}

	/**
	 * The news of the last turn that was played to its end.
	 */
	public List<TurnEvent> latest() {
		return latest;
	}
}
