package galaxy.plus.snapshot;

import galaxy.Product;
import galaxy.Tech;
import galaxy.planet.Coordinates;
import galaxy.planet.PlanetId;
import galaxy.race.RaceId;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlanetFactsTest {

	@Test
	void should_describe_an_inhabited_planet() {
		PlanetFacts facts = new PlanetFacts(planet(Optional.of(new RaceId("Red"))));

		assertEquals("Planet Terra", facts.title());
		assertTrue(facts.lines().containsAll(List.of(
				new Fact("Owner", "Red"),
				new Fact("Position", "1.50 : -2.00"),
				new Fact("Population", "500.00"),
				new Fact("Materials", "3.00"),
				new Fact("Produces", "Research engines")
		)));
	}

	@Test
	void should_leave_out_what_a_free_planet_cannot_have() {
		List<Fact> lines = new PlanetFacts(planet(Optional.empty())).lines();

		assertEquals(List.of("Owner", "Position", "Size", "Resources", "Materials"), lines.stream().map(Fact::name).toList());
		assertEquals("none", lines.getFirst().value());
	}

	@Test
	void should_only_know_where_an_unidentified_planet_is() {
		PlanetFacts facts = new PlanetFacts(new PlanetSnapshot(new PlanetId("7"), "#7", new Coordinates(1.5, -2), Optional.empty()));

		assertEquals("Planet #7", facts.title());
		assertEquals(List.of(new Fact("Owner", "unknown"), new Fact("Position", "1.50 : -2.00")), facts.lines());
	}

	private PlanetSnapshot planet(Optional<RaceId> owner) {
		return new PlanetSnapshot(new PlanetId("7"), "Terra", new Coordinates(1.5, -2),
				Optional.of(new PlanetDetails(owner, 1000, 10, 500, 400, 0, 0, 3, 425, owner.map(race -> new PlanetOutput(new Product.TechLevelsOf(Tech.ENGINES), 0.1)))));
	}
}
