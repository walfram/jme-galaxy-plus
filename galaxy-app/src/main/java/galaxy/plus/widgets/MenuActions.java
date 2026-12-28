package galaxy.plus.widgets;

/**
 * What a player can ask for in the menu over the map.
 */
public interface MenuActions {

	/**
	 * Opens the planet list, or closes it if it is open.
	 */
	void switchPlanetList();

	void createShipDesign();

	void showShipDesigns();

	void endTurn();
}
