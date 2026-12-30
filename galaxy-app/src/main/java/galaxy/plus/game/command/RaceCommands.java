package galaxy.plus.game.command;

import galaxy.Science;
import galaxy.order.DefineScience;
import galaxy.order.DiplomacyChange;
import galaxy.order.RemoveScience;
import galaxy.order.VoteFor;
import galaxy.plus.snapshot.Policy;
import galaxy.plus.snapshot.draft.ScienceDraft;
import galaxy.race.RaceId;

import java.util.Optional;

/**
 * Turns what the player decides for their whole race into orders: its sciences, how it treats others, and its votes.
 */
public final class RaceCommands {
	private final PlayerTurn turn;

	public RaceCommands(PlayerTurn turn) {
		this.turn = turn;
	}

	/**
	 * Lets the player's planets research a new mix of techs.
	 *
	 * @return why it can't be, or empty if it can
	 */
	public Optional<String> define(ScienceDraft draft) {
		return draft.problem().or(() -> turn.give("creating science " + draft.science().name(), () -> new DefineScience(turn.race(), draft.science())));
	}

	/**
	 * Removes a science that no planet of the player researches.
	 *
	 * @return why the game refused it, or empty if it didn't
	 */
	public Optional<String> remove(Science science) {
		return turn.give("removing science " + science.name(), () -> new RemoveScience(turn.race(), science));
	}

	/**
	 * Changes how the player treats another race. That race decides by itself how it treats the player.
	 *
	 * @throws IllegalStateException if the player can't give orders any more
	 */
	public void declare(RaceId other, Policy policy) {
		turn.perform("%s: %s".formatted(other.value(), policy.label()),
				() -> new DiplomacyChange(turn.race(), turn.game().races().raceById(other), policy.diplomacy()));
	}

	/**
	 * Gives all votes of the player to a race, which can be their own. They stay there until the next such order.
	 *
	 * @throws IllegalStateException if the player can't give orders any more, or if the race has left the game
	 */
	public void voteFor(RaceId other) {
		turn.perform("voting for " + other.value(), () -> new VoteFor(turn.race(), turn.game().races().raceById(other)));
	}
}
