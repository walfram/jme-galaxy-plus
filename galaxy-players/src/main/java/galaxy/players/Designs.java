package galaxy.players;

import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.order.DefineShipType;
import galaxy.ship.*;

import java.util.stream.Stream;

/**
 * The ship types of a {@link SimplePlayer}.
 */
final class Designs {

	ShipType transport() {
		return new ShipType("Transport", new Engines(17.42), new CargoBay(7.33));
	}

	ShipType warship() {
		return new ShipType("Cruiser", new Engines(49.5), new Weapons(2, 20.0), new Shields(18.5), new CargoBay(1.0));
	}

	/**
	 * As small and cheap as a ship can be.
	 */
	ShipType scout() {
		return new ShipType("Scout", new Engines(1.0));
	}

	/**
	 * Defines them, unless the race already has them.
	 */
	void defineIn(GameContext game, Race race) {
		Stream.of(transport(), warship(), scout())
				.filter(type -> !race.shipTypes().contains(type))
				.forEach(type -> game.give(new DefineShipType(race, type)));
	}
}
