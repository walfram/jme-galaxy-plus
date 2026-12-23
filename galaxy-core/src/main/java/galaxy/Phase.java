package galaxy;

import galaxy.context.GameContext;

public interface Phase {
	void execute(GameContext context);
}
