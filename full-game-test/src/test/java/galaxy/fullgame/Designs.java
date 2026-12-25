package galaxy.fullgame;

import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.order.DefineShipType;
import galaxy.ship.*;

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
	 * Defines them, unless the race already has them.
	 */
	void defineIn(GameContext game, Race race) {
		if (!race.shipTypes().contains(transport())) {
			game.give(new DefineShipType(race, transport()));
			game.give(new DefineShipType(race, warship()));
		}
	}
}
