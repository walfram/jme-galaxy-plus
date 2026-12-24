package galaxy.battle;

import galaxy.Race;

/**
 * Tells who is at war with whom at the place where a battle is fought.
 */
@FunctionalInterface
public interface Hostility {

	/**
	 * Whether the race attacks the other. The other may see it differently.
	 */
	boolean atWar(Race race, Race other);
}
