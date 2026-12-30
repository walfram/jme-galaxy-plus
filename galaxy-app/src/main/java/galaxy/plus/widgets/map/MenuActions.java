package galaxy.plus.widgets.map;

/**
 * What a player can ask for in the menu over the map.
 */
public interface MenuActions {

	/**
	 * Opens the planet list, or closes it if it is open.
	 */
	void switchPlanetList();

	/**
	 * Opens the list of ship groups, or closes it if it is open.
	 */
	void switchShipGroupList();

	/**
	 * Opens the report of the last turn, or closes it if it is open.
	 */
	void switchReport();

	/**
	 * Opens the list of races, or closes it if it is open.
	 */
	void switchDiplomacy();

	/**
	 * Opens the list of sciences, or closes it if it is open.
	 */
	void switchSciences();

	void createShipDesign();

	void showShipDesigns();

	/**
	 * Takes back the last order of this turn.
	 */
	void undo();

	void endTurn();
}
