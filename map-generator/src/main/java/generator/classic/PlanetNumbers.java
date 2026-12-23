package generator.classic;

import galaxy.planet.PlanetId;
import jme3utilities.math.noise.Generator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Planet IDs from 1 to {@code count}. As in OpenGS they are handed out in random order, so a
 * planet's number doesn't tell what kind of planet it is. The same seed gives the same order.
 */
final class PlanetNumbers {
	private final int count;
	private final long seed;

	PlanetNumbers(int count, long seed) {
		this.count = count;
		this.seed = seed;
	}

	List<PlanetId> shuffled() {
		List<PlanetId> ids = new ArrayList<>(count);
		for (int number = 1; number <= count; number++) {
			ids.add(new PlanetId(String.valueOf(number)));
		}
		Collections.shuffle(ids, new Generator(seed));
		return List.copyOf(ids);
	}
}
