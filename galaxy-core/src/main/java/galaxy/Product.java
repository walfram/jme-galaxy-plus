package galaxy;

import galaxy.ship.ShipType;

/**
 * What a {@link Production} makes, for showing it to a player.
 */
public sealed interface Product {

	record CapitalGoods() implements Product {
	}

	record RawMaterials() implements Product {
	}

	record TechLevelsOf(Tech tech) implements Product {
	}

	record LevelsOf(Science science) implements Product {
	}

	record ShipsOf(ShipType type) implements Product {
	}
}
