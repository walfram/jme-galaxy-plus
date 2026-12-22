package galaxy.battle.fleet;

import galaxy.Race;
import galaxy.ship.ShipGroup;

import java.util.List;

/**
 * A recipe for a race's fleet, picked by name in the battle simulator's config.
 * <p>
 * To add a kind, implement this interface and list it in {@link FleetKinds}.
 */
public interface FleetKind {

	/**
	 * The name used in the config, such as {@code system}.
	 */
	String name();

	/**
	 * One line on what the fleet holds.
	 */
	String description();

	/**
	 * Builds a fleet. The same race and seed always give the same fleet.
	 */
	List<ShipGroup> generate(Race race, long seed);
}
