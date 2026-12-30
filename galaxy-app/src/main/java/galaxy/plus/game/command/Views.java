package galaxy.plus.game.command;

import galaxy.planet.PlanetId;
import galaxy.plus.snapshot.Mission;
import galaxy.plus.snapshot.draft.DesignDraft;
import galaxy.ship.ShipGroupId;

import java.util.Optional;
import java.util.function.Function;

/**
 * What the player can look at, one at a time. Each is shown as the game is now, so a view that has given an order asks
 * for itself again. It then keeps its camera and open panels.
 */
public interface Views {

	void showMap();

	/**
	 * Shows the map instead if the player can't see the planet, for example because their last ships there are gone.
	 */
	void showPlanet(PlanetId id);

	/**
	 * Shows a planet, where the given ships are chosen if they are there.
	 */
	void showPlanet(PlanetId id, ShipGroupId marked);

	/**
	 * Shows the design the player was working on. Does nothing if their race has left the game.
	 */
	void showShipDesign();

	/**
	 * Shows this design instead of the one the player was working on.
	 */
	void showShipDesign(DesignDraft draft);

	/**
	 * Does nothing if the player's race has left the game.
	 */
	void showDesignList();

	/**
	 * Lets the player choose a planet on the map.
	 *
	 * @param onChoose gives the order for this planet, and says why the game refused it, if it did
	 */
	void chooseTarget(Mission mission, Function<PlanetId, Optional<String>> onChoose);
}
