package galaxy.context;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

/**
 * A saved game that was damaged or edited by hand is refused, with a message that names what is wrong.
 */
class BrokenSaveTest {

	private final ObjectMapper mapper = new ObjectMapper();
	private ObjectNode sample;

	@BeforeEach
	void setup() throws IOException {
		sample = (ObjectNode) mapper.readTree(getClass().getResourceAsStream("/sample-galaxy.json"));
	}

	@ParameterizedTest
	@CsvSource({
			"/map, size", "/entities/planets/0, size", "/entities/planets/0, resources", "/entities/planets/0, population",
			"/entities/planets/0, industry", "/entities/planets/0, materials", "/entities/planets/0, spentEffort",
			"/entities/shipGroups/0, size", "/entities/shipGroups/0/tech, ENGINES",
			"/factions/terran/techLevels, CARGO", "/factions/terran/shipTypes/scout, engines",
			"/factions/terran/shipTypes/scout, shields", "/factions/terran/shipTypes/scout, cargo",
			"/factions/terran/shipTypes/scout/weapons, guns", "/factions/terran/shipTypes/scout/weapons, caliber"
	})
	void should_refuse_text_and_numbers_below_zero(String object, String field) throws IOException {
		for (String wrong : new String[]{"\"many\"", "-1", "null", "1e999"}) {
			ObjectNode broken = sample.deepCopy();
			((ObjectNode) broken.at(object)).set(field, mapper.readTree(wrong));

			String message = refusal(broken);

			assertTrue(message.toLowerCase().contains(field.toLowerCase()), message);
		}
	}

	@Test
	void should_refuse_a_position_that_is_not_a_number() {
		((ObjectNode) sample.at("/entities/planets/0/coordinates")).put("x", "left");

		assertTrue(refusal(sample).contains("x must be a number"));
	}

	@Test
	void should_refuse_bad_cargo() {
		ObjectNode group = (ObjectNode) sample.at("/entities/shipGroups/0");
		for (String type : new String[]{"COLONISTS", "CAPITAL", "MATERIALS"}) {
			group.putObject("cargo").put("type", type).put("quantity", -1.0);
			assertTrue(refusal(sample).contains("quantity"));
			group.putObject("cargo").put("type", type).put("quantity", "full");
			assertTrue(refusal(sample).contains("quantity"));
		}
	}

	@Test
	void should_refuse_a_group_without_ships() {
		((ObjectNode) sample.at("/entities/shipGroups/0")).put("size", 0);

		assertTrue(refusal(sample).contains("must have ships"));
	}

	@Test
	void should_refuse_two_groups_with_the_same_id() {
		ArrayNode groups = (ArrayNode) sample.at("/entities/shipGroups");
		groups.add(groups.get(0).deepCopy());

		assertEquals("Duplicate ship group " + groups.get(0).get("id").asText(), refusal(sample));
	}

	@Test
	void should_refuse_two_productions_at_one_planet() {
		ArrayNode productions = (ArrayNode) sample.at("/entities/productions");
		productions.add(productions.get(0).deepCopy());

		assertTrue(refusal(sample).contains("more than one production"));
	}

	@Test
	void should_refuse_votes_for_an_unknown_race() {
		((ObjectNode) sample.at("/factions/terran")).put("votesFor", "nobody");

		assertEquals("Race terran votes for nobody, which isn't in the game", refusal(sample));
	}

	@ParameterizedTest
	@ValueSource(strings = {"planets", "shipGroups", "productions", "routes"})
	void should_refuse_text_instead_of_a_list(String list) {
		((ObjectNode) sample.get("entities")).put(list, "none");

		assertTrue(refusal(sample).startsWith(list + " must be a list"));
	}

	@Test
	void should_refuse_text_instead_of_races_or_ship_types() {
		ObjectNode withoutTypes = sample.deepCopy();
		((ObjectNode) withoutTypes.at("/factions/terran")).put("shipTypes", "none");
		assertTrue(refusal(withoutTypes).startsWith("shipTypes must be an object"));

		sample.put("factions", "none");
		assertTrue(refusal(sample).startsWith("factions must be an object"));
	}

	private String refusal(JsonNode save) {
		return assertThrows(IllegalArgumentException.class, () -> new JsonGameContext(save).parse()).getMessage();
	}
}
