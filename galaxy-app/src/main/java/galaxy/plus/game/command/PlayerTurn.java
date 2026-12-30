package galaxy.plus.game.command;

import galaxy.Order;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.plus.saving.Autosave;
import galaxy.plus.saving.PlayedGame;
import galaxy.plus.saving.SaveFailure;
import galaxy.plus.saving.UndoHistory;
import galaxy.plus.snapshot.GalaxySnapshot;
import galaxy.plus.snapshot.report.LastTurn;
import galaxy.plus.snapshot.report.TurnReport;
import galaxy.race.RaceId;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * The game being played, and the orders the player has given in this turn, which they can take back.
 */
public final class PlayerTurn {
	private final RaceId player;
	private final UndoHistory history = new UndoHistory();
	private PlayedGame played;

	/**
	 * @param played a new game, or one to continue
	 */
	public PlayerTurn(PlayedGame played) {
		this.played = played;
		this.player = played.player();
	}

	/**
	 * Another one after the player has taken an order back, so don't keep it.
	 */
	public GameContext game() {
		return played.game();
	}

	/**
	 * The race of the player.
	 *
	 * @throws IllegalStateException if it has left the game
	 */
	public Race race() {
		return game().races().playing().stream().filter(race -> race.raceId().equals(player)).findFirst()
				.orElseThrow(() -> new IllegalStateException("%s has left the game".formatted(player.value())));
	}

	/**
	 * What the player sees now. It takes a while to make on a large map.
	 */
	public GalaxySnapshot galaxy() {
		return new GalaxySnapshot(game(), player, played.races());
	}

	/**
	 * What happened in the last turn.
	 */
	public TurnReport report() {
		return played.report();
	}

	/**
	 * Gives an order that the player can take back.
	 *
	 * @param what it does, as it follows the word "Undo"
	 * @throws IllegalStateException    if the game refuses it now
	 * @throws IllegalArgumentException if the game would always refuse it
	 */
	public void perform(String what, Supplier<Order> order) {
		history.record(what, played, () -> game().give(order.get()));
	}

	/**
	 * Like {@link #perform}, for an order that the game may refuse.
	 *
	 * @return why the game refused the order, or empty if it didn't
	 */
	public Optional<String> give(String what, Supplier<Order> order) {
		try {
			perform(what, order);
			return Optional.empty();
		} catch (IllegalArgumentException | IllegalStateException refusal) {
			return Optional.of(refusal.getMessage());
		}
	}

	/**
	 * What the last order of this turn did, or empty if there is none to take back.
	 */
	public Optional<String> lastOrder() {
		return history.last();
	}

	/**
	 * Takes back the last order of this turn. Does nothing if there is none.
	 */
	public void undo() {
		history.takeBack().ifPresent(before -> played = before);
	}

	/**
	 * Call it when the game has played the turn. The orders stay as they are from now on, and there is a new report.
	 */
	public void end() {
		history.clear();
		played = played.with(new LastTurn(game(), player).report());
	}

	/**
	 * @return why it can't be saved, or empty if it is
	 */
	public Optional<SaveFailure> saveTo(Autosave autosave) {
		return autosave.save(played);
	}
}
