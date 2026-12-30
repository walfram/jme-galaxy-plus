package galaxy.plus.game.command;

import galaxy.order.DefineShipType;
import galaxy.order.NameShipType;
import galaxy.order.RemoveShipType;
import galaxy.plus.snapshot.ShipDesign;
import galaxy.plus.snapshot.draft.TypedName;
import galaxy.ship.ShipType;

import java.util.List;
import java.util.Optional;

/**
 * Turns what the player does with ship designs into orders.
 */
public final class DesignCommands {
	private final PlayerTurn turn;

	public DesignCommands(PlayerTurn turn) {
		this.turn = turn;
	}

	/**
	 * All designs of the player.
	 *
	 * @throws IllegalStateException if the player's race has left the game
	 */
	public List<ShipDesign> all() {
		return turn.race().shipTypes().all().stream().map(type -> new ShipDesign(type, turn.race(), turn.game())).toList();
	}

	/**
	 * Lets the player's planets build a new kind of ship.
	 *
	 * @return why the game refused it, or empty if it didn't
	 */
	public Optional<String> define(ShipType design) {
		return turn.give("designing " + design.name(), () -> new DefineShipType(turn.race(), design));
	}

	/**
	 * Removes a design that is no longer used.
	 *
	 * @return why the game refused it, or empty if it didn't
	 */
	public Optional<String> remove(ShipType design) {
		return turn.give("removing " + design.name(), () -> new RemoveShipType(turn.race(), design));
	}

	/**
	 * Gives a design another name, and with it all its ships. If the same design already has this name, the two become
	 * one.
	 *
	 * @return why it can't have this name, or empty if it can
	 */
	public Optional<String> rename(ShipType design, String name) {
		TypedName typed = new TypedName(name);
		return typed.problem().or(() -> turn.give("renaming " + design.name(), () -> new NameShipType(turn.race(), design, typed.value())));
	}
}
