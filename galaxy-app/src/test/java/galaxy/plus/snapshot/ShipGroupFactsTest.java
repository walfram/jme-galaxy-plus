package galaxy.plus.snapshot;

import galaxy.planet.PlanetId;
import galaxy.race.RaceId;
import galaxy.ship.Engines;
import galaxy.ship.ShipGroupId;
import galaxy.ship.ShipType;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ShipGroupFactsTest {

	@Test
	void should_tell_who_is_there_and_who_leaves() {
		assertEquals(
				List.of(new Fact("Red: 2 x Drone", "in orbit"), new Fact("Red: 2 x Drone", "leaves for Terra")),
				new ShipGroupFacts(List.of(group(Optional.empty()), group(Optional.of("Terra")))).lines());
	}

	@Test
	void should_say_that_there_are_none() {
		assertEquals(List.of(new Fact("No ships here", "")), new ShipGroupFacts(List.of()).lines());
	}

	@Test
	void should_count_those_that_do_not_fit() {
		List<Fact> lines = new ShipGroupFacts(Collections.nCopies(23, group(Optional.empty()))).lines();
		assertEquals(21, lines.size());
		assertEquals("and 3 more", lines.getLast().name());
		assertEquals(20, new ShipGroupFacts(Collections.nCopies(20, group(Optional.empty()))).lines().size());
	}

	private ShipGroupSnapshot group(Optional<String> destination) {
		return new ShipGroupSnapshot(new ShipGroupId("1"), new RaceId("Red"), new ShipType("Drone", new Engines(1.0)), 2, Optional.of(new PlanetId("7")), destination);
	}
}
