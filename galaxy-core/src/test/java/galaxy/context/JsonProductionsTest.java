package galaxy.context;

import com.fasterxml.jackson.databind.ObjectMapper;
import galaxy.Fixtures;
import galaxy.Planet;
import galaxy.Race;
import galaxy.ShipTypes;
import galaxy.planet.*;
import galaxy.production.CapitalProduction;
import galaxy.production.ShipGroupBuildProduction;
import galaxy.race.RaceId;
import galaxy.ship.TechLevels;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JsonProductionsTest {

	private final Race race = new Race(new RaceId("terran"), new TechLevels(), new ShipTypes(List.of(Fixtures.drone())));
	private final Planet planet = Fixtures.developedPlanet(race);
	private final ShipGroups shipGroups = new ShipGroups();

	@Test
	void should_read_production_by_type() throws IOException {
		assertInstanceOf(CapitalProduction.class, read("CAPITAL").atPlanet(planet).orElseThrow());
	}

	@Test
	void should_put_built_ships_into_the_given_ship_groups() throws IOException {
		Productions productions = read("SHIPS");
		assertInstanceOf(ShipGroupBuildProduction.class, productions.atPlanet(planet).orElseThrow());

		productions.atPlanet(planet).orElseThrow().produce();

		assertEquals(1, shipGroups.atPlanet(planet).size());
	}

	@Test
	void should_name_the_unknown_type() {
		IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> read("TERRAFORMING"));
		assertTrue(e.getMessage().contains("TERRAFORMING"), e.getMessage());
	}

	private Productions read(String type) throws IOException {
		String json = """
				[{"planetId": "%s", "type": "%s", "target": "drone"}]
				""".formatted(planet.planetId().value(), type);
		return new Productions(
				new JsonProductions(new ObjectMapper().readTree(json), new Planets(List.of(planet)), shipGroups).parse()
		);
	}

}
