package galaxy.plus.snapshot;

import galaxy.planet.Coordinates;

/**
 * Where ships are going.
 *
 * @param destination name of the planet
 * @param turns       until they are there, at least 1
 */
public record Journey(String destination, Coordinates goal, int turns) {

	public String text() {
		return "to %s, %s".formatted(destination, new Turns(turns).text());
	}
}
