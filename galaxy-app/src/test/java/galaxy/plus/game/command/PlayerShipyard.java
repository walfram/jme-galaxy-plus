package galaxy.plus.game.command;

import galaxy.Planet;
import galaxy.Race;
import galaxy.planet.PlanetId;
import galaxy.plus.game.GameOptions;
import galaxy.plus.game.GeneratedGame;
import galaxy.plus.saving.PlayedGame;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipGroupId;
import galaxy.ship.ShipType;

/**
 * A new game for tests in which ships appear without being built. Red is the player, and Green the other race.
 * Everything is looked up again each time, because the game is another one after an order has been taken back.
 */
final class PlayerShipyard {
	private final PlayerTurn turn;

	PlayerShipyard() {
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		this.turn = new PlayerTurn(new PlayedGame(generated.start(), generated.player()));
	}

	PlayerTurn turn() {
		return turn;
	}

	Race green() {
		return turn.game().races().playing().getLast();
	}

	Planet home() {
		return turn.game().planets().ownedBy(turn.race()).getFirst();
	}

	PlanetId homeId() {
		return home().planetId();
	}

	Planet colony() {
		return turn.game().planets().ownedBy(turn.race()).getLast();
	}

	/**
	 * Ships of the player at their home planet.
	 */
	ShipGroupId build(ShipType type, int ships) {
		// a saved game needs to know the type
		if (turn.race().shipTypes().all().stream().noneMatch(type::equals)) {
			turn.race().shipTypes().add(type);
		}
		ShipGroup group = new ShipGroup(turn.race(), type, ships);
		turn.game().shipGroups().orbit(group, home());
		return group.shipGroupId();
	}

	ShipGroup group(ShipGroupId id) {
		return turn.game().shipGroups().findById(id).orElseThrow();
	}

	boolean exists(ShipGroupId id) {
		return turn.game().shipGroups().findById(id).isPresent();
	}
}
