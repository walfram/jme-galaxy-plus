package galaxy.plus.widgets.design;

import galaxy.plus.snapshot.ShipDesign;

/**
 * What a player can ask for in the list of ship designs.
 */
public interface DesignActions {

	/**
	 * Shows this one.
	 */
	void choose(ShipDesign design);

	/**
	 * Starts a new design with the parts of this one.
	 */
	void copy(ShipDesign design);

	void remove(ShipDesign design);
}
