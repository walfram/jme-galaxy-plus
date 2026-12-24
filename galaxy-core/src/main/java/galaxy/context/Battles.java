package galaxy.context;

import galaxy.Planet;

import java.util.ArrayList;
import java.util.List;

/**
 * The battles of the current turn, in the order they were fought. A planet can have two of them,
 * because ships fight both before departure and after arrival.
 */
public final class Battles {

	private final List<PlanetBattle> battles = new ArrayList<>();

	public void add(PlanetBattle battle) {
		battles.add(battle);
	}

	/**
	 * Forgets all battles, because a new turn starts.
	 */
	public void clear() {
		battles.clear();
	}

	public List<PlanetBattle> all() {
		return List.copyOf(battles);
	}

	public List<PlanetBattle> at(Planet planet) {
		return battles.stream().filter(battle -> battle.planet().equals(planet)).toList();
	}
}
