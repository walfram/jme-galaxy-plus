package galaxy.context;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import galaxy.Planet;
import galaxy.Race;
import galaxy.planet.PlanetId;
import galaxy.race.RaceId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LookupTest {

	private final Race terran = new Race("terran");
	private final Races races = new Races(List.of(terran));

	@Test
	void should_name_the_unknown_id() {
		assertUnknown("krynn", () -> races.raceById("krynn"));
		assertUnknown("krynn", () -> races.raceById(new RaceId("krynn")));
		assertUnknown("planet-9", () -> new Planets(List.of()).findById(new PlanetId("planet-9")));
		assertUnknown("cruiser", () -> terran.shipType("cruiser"));
	}

	@Test
	void should_read_planet_owner() throws IOException {
		assertEquals(Optional.of(terran), new Planet(planetJson("\"terran\""), races).owner());
		assertEquals(Optional.empty(), new Planet(planetJson("null"), races).owner());
	}

	@Test
	void should_reject_planet_with_unknown_owner() throws IOException {
		JsonNode json = planetJson("\"krynn\"");

		assertUnknown("krynn", () -> new Planet(json, races));
	}

	private static void assertUnknown(String id, Executable lookup) {
		IllegalArgumentException e = assertThrows(IllegalArgumentException.class, lookup);
		assertTrue(e.getMessage().contains(id), e.getMessage());
	}

	private static JsonNode planetJson(String raceId) throws IOException {
		return new ObjectMapper().readTree("""
				{
					"planetId": "1", "name": "Terra", "raceId": %s,
					"coordinates": {"x": 1.0, "y": 2.0}, "size": 1000.0, "resources": 10.0
				}
				""".formatted(raceId));
	}

}
