package galaxy.context;

import com.fasterxml.jackson.databind.ObjectMapper;
import galaxy.Fixtures;
import galaxy.Planet;
import galaxy.Race;
import galaxy.ShipTypes;
import galaxy.cargo.*;
import galaxy.race.RaceId;
import galaxy.ship.TechLevels;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JsonShipGroupsTest {

	private final Race race = new Race(new RaceId("terran"), new TechLevels(), new ShipTypes(List.of(Fixtures.hauler())));
	private final Planet planet = Fixtures.developedPlanet(race);

	@Test
	void should_read_every_kind_of_cargo() throws IOException {
		assertEquals(new Colonists(1.0), cargo("""
				, "cargo": {"type": "COLONISTS", "quantity": 1.0}"""));
		assertEquals(new Materials(1.0), cargo("""
				, "cargo": {"type": "MATERIALS", "quantity": 1.0}"""));
		assertEquals(new Capital(1.0), cargo("""
				, "cargo": {"type": "CAPITAL", "quantity": 1.0}"""));
	}

	@Test
	void should_read_missing_cargo_as_empty() throws IOException {
		assertEquals(new EmptyCargo(), cargo(""));
	}

	@Test
	void should_name_the_unknown_cargo_type() {
		IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> cargo("""
				, "cargo": {"type": "COLONIST", "quantity": 1.0}"""));
		assertTrue(e.getMessage().contains("COLONIST"), e.getMessage());
	}

	@Test
	void should_reject_cargo_without_type() {
		assertThrows(IllegalArgumentException.class, () -> cargo("""
				, "cargo": {"quantity": 1.0}"""));
	}

	private Cargo cargo(String cargoField) throws IOException {
		String json = """
				[{
					"id": 1, "owner": "terran", "type": "Hauler", "size": 1, "state": "ORBIT", "planetId": "%s",
					"tech": {"ENGINES": 1.0, "WEAPONS": 1.0, "SHIELDS": 1.0, "CARGO": 1.0}%s
				}]
				""".formatted(planet.planetId().value(), cargoField);
		return new JsonShipGroups(new ObjectMapper().readTree(json), new Races(List.of(race)), new Planets(List.of(planet)))
				.parse().orbiting().getFirst().group().cargo();
	}

}
