package galaxy.phase;

import galaxy.Phase;
import galaxy.context.GameContext;

/**
 * Ends the turn for the news, so that whatever happens later belongs to the next one.
 */
public final class PublishNews implements Phase {
	@Override
	public void execute(GameContext context) {
		context.news().publish();
	}
}
