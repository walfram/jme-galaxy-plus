package galaxy.plus.widgets.planet;

import galaxy.Product;
import galaxy.plus.snapshot.Freight;

/**
 * What a player can ask for at a planet, apart from its ships.
 */
public interface PlanetOrders {

	void rename(String name);

	void produce(Product product);

	/**
	 * Lets the player choose where a cargo route goes, whether or not there is one for this already.
	 */
	void chooseRoute(Freight freight);

	void endRoute(Freight freight);

	/**
	 * Takes back the last order of this turn.
	 */
	void undo();

	/**
	 * Goes back to the map.
	 */
	void leave();
}
