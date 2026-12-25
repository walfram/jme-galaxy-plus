package galaxy.fullgame;

import galaxy.context.GameContext;

import java.io.PrintStream;

/**
 * Prints the main events of every turn, besides how the game starts and ends.
 */
final class FullStory implements Story {
	private final PrintStream out;
	private final Story frame;

	FullStory(PrintStream out, String title) {
		this.out = out;
		this.frame = new ShortStory(out, title);
	}

	@Override
	public void begin(GameContext game) {
		frame.begin(game);
	}

	@Override
	public TurnStory turn(GameContext game) {
		return new PrintedTurn(out, game);
	}

	@Override
	public void end(GameContext game) {
		frame.end(game);
	}
}
