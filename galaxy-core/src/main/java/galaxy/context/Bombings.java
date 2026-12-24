package galaxy.context;

import galaxy.Planet;
import galaxy.bombing.Bombing;

import java.util.ArrayList;
import java.util.List;

/**
 * The bombings of the current turn, in the order they happened. A planet has one for each race that
 * bombed it.
 */
public final class Bombings {

	private final List<Bombing> bombings = new ArrayList<>();

	public void add(Bombing bombing) {
		bombings.add(bombing);
	}

	/**
	 * Forgets all bombings, because a new turn starts.
	 */
	public void clear() {
		bombings.clear();
	}

	public List<Bombing> all() {
		return List.copyOf(bombings);
	}

	public List<Bombing> at(Planet planet) {
		return bombings.stream().filter(bombing -> bombing.planet().equals(planet)).toList();
	}
}
