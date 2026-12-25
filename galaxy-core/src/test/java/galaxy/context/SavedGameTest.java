package galaxy.context;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.Diplomacy;
import galaxy.Fixtures;
import galaxy.GalaxyMap;
import galaxy.Planet;
import galaxy.Production;
import galaxy.Race;
import galaxy.Science;
import galaxy.Tech;
import galaxy.battle.report.BattleReport;
import galaxy.cargo.Capital;
import galaxy.cargo.Colonists;
import galaxy.cargo.EmptyCargo;
import galaxy.cargo.Materials;
import galaxy.order.GiftShipGroup;
import galaxy.order.NamePlanet;
import galaxy.order.NameShipType;
import galaxy.order.SetRoute;
import galaxy.order.SplitShipGroup;
import galaxy.order.UpgradeShipGroup;
import galaxy.phase.StandardTurn;
import galaxy.production.ResearchScienceProduction;
import galaxy.production.ShipGroupBuildProduction;
import galaxy.race.QuitCountdown;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipGroupId;
import galaxy.upgrade.HighestLevels;
import galaxy.victory.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Compares JSON instead of objects, because planets and races are equal as soon as their IDs are.
 */
class SavedGameTest {

	private final ObjectMapper mapper = new ObjectMapper();
	private final Race terran = new Race("terran");
	private final Race krynn = new Race("krynn");
	private final Planet planet = Fixtures.developedPlanet(terran);

	private JsonNode sample;

	@BeforeEach
	void setup() throws IOException {
		sample = mapper.readTree(getClass().getResourceAsStream("/sample-galaxy.json"));
	}

	@Test
	void should_save_the_same_game_after_loading_it() throws IOException {
		JsonNode saved = saved(new JsonGameContext(sample).parse());

		assertEquals(saved, saved(new JsonGameContext(saved).parse()));
	}

	@Test
	void should_save_everything_it_reads_from_the_sample() throws IOException {
		JsonNode saved = saved(new JsonGameContext(sample).parse());

		assertEquals(12, saved.get("turn").asInt());
		assertEquals(sample.get("map"), saved.get("map"));
		assertContains(sample.get("factions"), saved.get("factions"), "factions");
		for (String entities : List.of("planets", "shipGroups", "productions")) {
			assertContains(sample.get("entities").get(entities), saved.get("entities").get(entities), entities);
		}
	}

	@Test
	void should_play_on_the_same_after_loading() throws IOException {
		GameContext original = new JsonGameContext(sample).parse();
		new StandardTurn(new Random(7)).execute(original);
		GameContext loaded = new JsonGameContext(saved(original)).parse();

		for (int turn = 0; turn < 3; turn++) {
			new StandardTurn(new Random(turn)).execute(original);
			new StandardTurn(new Random(turn)).execute(loaded);
		}

		assertEquals(withoutShipGroupIds(original), withoutShipGroupIds(loaded));
	}

	@Test
	void should_go_on_counting_turns_after_loading() throws IOException {
		GameContext loaded = new JsonGameContext(sample).parse();

		new StandardTurn(new Random(7)).execute(loaded);

		assertEquals(13, new JsonGameContext(saved(loaded)).parse().turn().number());
	}

	@Test
	void should_load_a_game_saved_before_turns_were_counted() {
		((ObjectNode) sample).remove("turn");

		assertEquals(0, new JsonGameContext(sample).parse().turn().number());
	}

	@Test
	void should_refuse_a_turn_that_is_not_a_whole_number_from_zero() {
		ObjectNode game = (ObjectNode) sample;

		game.put("turn", -1);
		assertThrows(IllegalArgumentException.class, () -> new JsonGameContext(game).parse());
		game.put("turn", 1.5);
		assertThrows(IllegalArgumentException.class, () -> new JsonGameContext(game).parse());
		game.put("turn", "twelve");
		assertThrows(IllegalArgumentException.class, () -> new JsonGameContext(game).parse());
		game.putNull("turn");
		assertThrows(IllegalArgumentException.class, () -> new JsonGameContext(game).parse());
	}

	@Test
	void should_not_save_battles() throws IOException {
		GameContext game = new JsonGameContext(sample).parse();
		JsonNode before = saved(game);

		game.battles().add(new PlanetBattle(planet, new BattleReport(7, 0, List.of(), List.of(), List.of())));

		assertEquals(before, saved(game));
	}

	@Test
	void should_keep_colonists_capital_and_materials() throws IOException {
		planet.unloadColonists(new Colonists(10.0));
		planet.unloadCapital(new Capital(200.0));
		planet.unloadMaterials(new Materials(3.5));

		Planet loaded = reloaded(new Productions()).planets().findById(planet.planetId());

		assertEquals(10.0, loaded.colonists().quantity());
		assertEquals(200.0, loaded.capital().quantity());
		assertEquals(3.5, loaded.materials().quantity());
	}

	@Test
	void should_keep_diplomacy() throws IOException {
		terran.declarePeaceTo(krynn);

		Races loaded = reloaded(new Productions()).races();

		assertEquals(Diplomacy.PEACE, loaded.raceById("terran").statusWith(krynn));
		assertEquals(Diplomacy.WAR, loaded.raceById("krynn").statusWith(terran));
	}

	@Test
	void should_keep_guard() throws IOException {
		terran.declare(Diplomacy.GUARD, krynn);

		Races loaded = reloaded(new Productions()).races();

		assertEquals(Diplomacy.GUARD, loaded.raceById("terran").statusWith(krynn));
	}

	@Test
	void should_load_a_game_saved_before_guard_existed() throws IOException {
		JsonNode saved = saved(new JsonGameContext(sample).parse());
		saved.get("factions").forEach(race -> ((ObjectNode) race).remove("guards"));

		Races loaded = new JsonGameContext(saved).parse().races();

		assertEquals(Diplomacy.PEACE, loaded.raceById("terran").statusWith(krynn));
	}

	@Test
	void should_refuse_a_race_both_at_peace_and_guarded_against() {
		((ObjectNode) sample.get("factions").get("terran")).putArray("guards").add("krynn");

		Exception refused = assertThrows(IllegalArgumentException.class, () -> new JsonGameContext(sample).parse());

		assertTrue(refused.getMessage().contains("krynn"), refused.getMessage());
	}

	@Test
	void should_keep_sciences_and_their_production() throws IOException {
		Science science = new Science("fast-and-safe", Map.of(Tech.ENGINES, 0.75, Tech.SHIELDS, 0.25));
		terran.sciences().add(science);

		GameContext loaded = reloaded(new Productions(Map.of(planet, new ResearchScienceProduction(planet, science))));

		assertEquals(science, loaded.races().raceById("terran").sciences().findByName("fast-and-safe"));
		assertInstanceOf(ResearchScienceProduction.class, loaded.productions().atPlanet(planet).orElseThrow());
	}

	@Test
	void should_keep_an_unfinished_ship() throws IOException {
		terran.shipTypes().add(Fixtures.battleCruiser());
		// 99 mass is made each turn, and one battle cruiser needs exactly 99
		Production production = new ShipGroupBuildProduction(planet, Fixtures.battleCruiser(), new ShipGroups());
		production.produce();

		Production loaded = reloaded(new Productions(Map.of(planet, production))).productions().atPlanet(planet).orElseThrow();
		double unfinished = production.cancel().quantity();

		assertTrue(unfinished > 0.0);
		assertEquals(unfinished, loaded.cancel().quantity());
	}

	@Test
	void should_keep_an_upgrade_and_the_effort_it_cost() throws IOException {
		terran.shipTypes().add(Fixtures.drone());
		terran.research(Tech.ENGINES, 1.0);
		ShipGroup drones = new ShipGroup(terran, Fixtures.drone(), 100);
		ShipGroups shipGroups = new ShipGroups();
		shipGroups.orbit(drones, planet);
		GameContext game = new GameContext(new GalaxyMap(100.0), new Races(List.of(terran)), new Planets(List.of(planet)), shipGroups, new Productions());
		new UpgradeShipGroup(terran, drones, new HighestLevels()).applyTo(game);

		GameContext loaded = new JsonGameContext(saved(game)).parse();

		assertEquals(500.0, loaded.planets().findById(planet.planetId()).effort().value());
		assertEquals(2.0, loaded.shipGroups().upgrading().getFirst().group().techLevels().engines().value());
	}

	@Test
	void should_keep_both_groups_after_a_split() throws IOException {
		terran.shipTypes().add(Fixtures.drone());
		ShipGroup drones = new ShipGroup(terran, Fixtures.drone(), 10);
		ShipGroups shipGroups = new ShipGroups();
		shipGroups.orbit(drones, planet);
		GameContext game = new GameContext(new GalaxyMap(100.0), new Races(List.of(terran)), new Planets(List.of(planet)), shipGroups, new Productions());
		new SplitShipGroup(terran, drones, 3, new ShipGroupId("new")).applyTo(game);

		ShipGroups loaded = new JsonGameContext(saved(game)).parse().shipGroups();

		assertEquals(3, loaded.findById(new ShipGroupId("new")).orElseThrow().groupSize());
		assertEquals(7, loaded.findById(drones.shipGroupId()).orElseThrow().groupSize());
	}

	@Test
	void should_keep_which_races_gave_orders() throws IOException {
		terran.noteOrder();

		Races loaded = reloaded(new Productions()).races();

		assertEquals(List.of(krynn), loaded.withoutOrders());
	}

	@Test
	void should_keep_how_long_races_stay_without_orders() throws IOException {
		terran.askToQuit();
		terran.countDownToQuit();

		Races loaded = reloaded(new Productions()).races();

		assertEquals(new QuitCountdown(2, true), loaded.raceById("terran").quitCountdown());
		assertEquals(new QuitCountdown(6, false), loaded.raceById("krynn").quitCountdown());
	}

	@Test
	void should_load_a_game_saved_before_races_could_quit() throws IOException {
		ObjectNode saved = (ObjectNode) saved(new JsonGameContext(sample).parse());
		saved.remove("quitRaces");
		saved.get("factions").forEach(race -> ((ObjectNode) race).remove(List.of("turnsUntilQuit", "quitting")));

		Races loaded = new JsonGameContext(saved).parse().races();

		assertEquals(new QuitCountdown(), loaded.raceById("terran").quitCountdown());
		assertFalse(loaded.hasQuit(terran));
	}

	@Test
	void should_keep_which_races_have_quit() throws IOException {
		GameContext game = reloaded(new Productions());
		game.races().remove(krynn);

		Races loaded = new JsonGameContext(saved(game)).parse().races();

		assertEquals(List.of(terran), loaded.playing());
		assertTrue(loaded.hasQuit(krynn));
	}

	@Test
	void planets_should_explode_the_same_after_loading() throws IOException {
		GameContext original = new JsonGameContext(sample).parse();
		GameContext loaded = new JsonGameContext(saved(original)).parse();

		for (int turn = 0; turn < 7; turn++) {
			new StandardTurn(new Random(turn)).execute(original);
			new StandardTurn(new Random(turn)).execute(loaded);
		}

		assertEquals(0, loaded.races().size());
		assertEquals(saved(original), saved(loaded));
	}

	@Test
	void should_keep_fleets() throws IOException {
		GameContext loaded = new JsonGameContext(saved(new JsonGameContext(sample).parse())).parse();

		assertEquals(List.of("3"), loaded.shipGroups().fleet(terran, "Logistics").stream().map(group -> group.shipGroupId().value()).toList());
		assertTrue(loaded.shipGroups().hasFleet(new Race("zalthor"), "Strike"));
		assertFalse(loaded.shipGroups().hasFleet(terran, "Strike"));
	}

	@Test
	void should_keep_a_new_ship_type_name() throws IOException {
		GameContext game = new JsonGameContext(sample).parse();
		Race owner = game.races().raceById("terran");
		ShipGroup group = new ShipGroup(owner, owner.shipType("freighter"), 2);
		game.shipGroups().orbit(group, game.planets().ownedBy(owner).getFirst());
		game.give(new NameShipType(owner, group.type(), "truck"));

		GameContext loaded = new JsonGameContext(saved(game)).parse();

		assertEquals(group.type(), loaded.races().raceById("terran").shipType("truck"));
		assertEquals("truck", loaded.shipGroups().findById(group.shipGroupId()).orElseThrow().type().name());
	}

	@Test
	void should_keep_a_new_planet_name() throws IOException {
		GameContext game = new JsonGameContext(sample).parse();
		Race owner = game.races().raceById("terran");
		Planet home = game.planets().ownedBy(owner).getFirst();
		game.give(new NamePlanet(owner, home, "New Terra"));

		GameContext loaded = new JsonGameContext(saved(game)).parse();

		assertTrue(loaded.planets().findById(home.planetId()).isNamed("New Terra"));
	}

	@Test
	void should_keep_a_gift_in_transfer() throws IOException {
		GameContext game = new JsonGameContext(sample).parse();
		Planet home = game.planets().ownedBy(terran).getFirst();
		Race owner = game.races().raceById("terran");
		ShipGroup group = new ShipGroup(owner, owner.shipType("freighter"), 2);
		game.shipGroups().orbit(group, home);
		game.shipGroups().launch(group, game.planets().ownedBy(krynn).getFirst());
		game.give(new GiftShipGroup(owner, group, game.races().raceById("krynn")));

		JsonNode saved = saved(game);

		GameContext loaded = new JsonGameContext(saved).parse();
		assertEquals(saved, saved(loaded));
		assertTrue(loaded.shipGroups().transferring().stream().anyMatch(state ->
				state.group().shipGroupId().equals(group.shipGroupId()) && state.group().owner().equals(krynn)));
	}

	@Test
	void should_refuse_a_fleet_in_two_places() {
		long moved = sample.get("entities").get("shipGroups").valueStream()
				.filter(group -> group.get("owner").asText().equals("terran"))
				.peek(group -> ((ObjectNode) group).put("fleetId", "Logistics"))
				.count();
		assertTrue(moved > 1);

		assertThrows(IllegalStateException.class, () -> new JsonGameContext(sample).parse());
	}

	@Test
	void should_keep_routes() throws IOException {
		GameContext game = new JsonGameContext(sample).parse();
		Planet source = game.planets().ownedBy(terran).getFirst();
		game.give(new SetRoute(terran, source, new Materials(), source));
		game.give(new SetRoute(terran, source, new EmptyCargo(), source));

		GameContext loaded = new JsonGameContext(saved(game)).parse();

		assertEquals(2, loaded.routes().from(source).size());
		assertEquals(game.routes().from(source), loaded.routes().from(source));
	}

	@Test
	void should_load_a_game_saved_before_there_were_routes() throws IOException {
		ObjectNode saved = (ObjectNode) saved(new JsonGameContext(sample).parse());
		((ObjectNode) saved.get("entities")).remove("routes");

		GameContext loaded = new JsonGameContext(saved).parse();

		assertTrue(loaded.planets().ownedBy(terran).stream().allMatch(source -> loaded.routes().from(source).isEmpty()));
	}

	@Test
	void should_refuse_routes_with_unknown_planets_or_cargo() {
		String home = sample.get("entities").get("planets").get(0).get("planetId").asText();
		ObjectNode route = ((ObjectNode) sample.get("entities")).putArray("routes").addObject();

		route.put("planetId", home).put("cargo", "GOLD").put("destinationId", home);
		assertThrows(IllegalArgumentException.class, () -> new JsonGameContext(sample).parse());
		route.put("cargo", "CAPITAL").put("destinationId", "nowhere");
		assertThrows(IllegalArgumentException.class, () -> new JsonGameContext(sample).parse());
	}

	@Test
	void should_keep_votes() throws IOException {
		terran.voteFor(krynn);

		Races loaded = reloaded(new Productions()).races();

		assertEquals(krynn.raceId(), loaded.raceById("terran").votesFor());
		assertEquals(krynn.raceId(), loaded.raceById("krynn").votesFor());
	}

	@Test
	void should_keep_how_the_game_is_won_and_by_whom() throws IOException {
		RequiredShare share = new RequiredShare(0.6);
		for (VictoryCondition condition : List.of(new AllianceVictory(share), new SingleVictory(share), new ElectedVictory(share), new NoVictory())) {
			Victory won = new Victory(condition, true, List.of(terran.raceId(), krynn.raceId()));
			ObjectNode saved = mapper.createObjectNode();
			won.serializeTo(saved);

			Victory loaded = new Victory(saved);

			ObjectNode again = mapper.createObjectNode();
			loaded.serializeTo(again);
			assertEquals(saved, again);
			assertTrue(loaded.isOver());
			assertEquals(List.of(terran.raceId(), krynn.raceId()), loaded.winners());
		}
	}

	@Test
	void should_load_a_game_saved_before_it_could_be_won() throws IOException {
		ObjectNode saved = (ObjectNode) saved(new JsonGameContext(sample).parse());
		saved.remove("victory");
		saved.get("factions").forEach(race -> ((ObjectNode) race).remove("votesFor"));

		GameContext loaded = new JsonGameContext(saved).parse();

		assertFalse(loaded.victory().isOver());
		assertEquals(terran.raceId(), loaded.races().raceById("terran").votesFor());
	}

	@Test
	void should_refuse_an_unknown_condition_or_a_bad_share() {
		ObjectNode victory = ((ObjectNode) sample).putObject("victory");

		victory.put("condition", "strongest").put("share", 0.5);
		assertThrows(IllegalArgumentException.class, () -> new JsonGameContext(sample).parse());
		victory.put("condition", "alliance").put("share", 2.0);
		assertThrows(IllegalArgumentException.class, () -> new JsonGameContext(sample).parse());
		victory.put("share", "most");
		assertThrows(IllegalArgumentException.class, () -> new JsonGameContext(sample).parse());
	}

	@Test
	void should_keep_automatic_unloading() throws IOException {
		terran.changeAutoUnload(true);

		Races loaded = reloaded(new Productions()).races();

		assertTrue(loaded.raceById("terran").unloadsAutomatically());
		assertFalse(loaded.raceById("krynn").unloadsAutomatically());
	}

	@Test
	void should_load_a_game_saved_before_orders_were_noted() throws IOException {
		JsonNode saved = saved(new JsonGameContext(sample).parse());
		JsonNode old = saved.deepCopy();
		old.get("factions").forEach(race -> ((ObjectNode) race).remove(List.of("gaveOrders", "autoUnload")));

		assertNotEquals(saved, old);
		assertEquals(saved, saved(new JsonGameContext(old).parse()));
	}

	@Test
	void should_load_a_game_saved_before_effort_could_be_spent() throws IOException {
		JsonNode saved = saved(new JsonGameContext(sample).parse());
		JsonNode old = saved.deepCopy();
		old.get("entities").get("planets").forEach(json -> ((ObjectNode) json).remove("spentEffort"));

		assertNotEquals(saved, old);
		assertEquals(saved, saved(new JsonGameContext(old).parse()));
	}

	private GameContext reloaded(Productions productions) throws IOException {
		GameContext game = new GameContext(
				new GalaxyMap(100.0),
				new Races(List.of(terran, krynn)),
				new Planets(List.of(planet)),
				new ShipGroups(),
				productions
		);
		return new JsonGameContext(saved(game)).parse();
	}

	/**
	 * Written as text and read again, as it would be from a file.
	 */
	private JsonNode saved(GameContext game) throws IOException {
		ObjectNode json = mapper.createObjectNode();
		game.serializeTo(json);
		return mapper.readTree(mapper.writeValueAsString(json));
	}

	/**
	 * New ship groups get random IDs, so those differ even when nothing else does.
	 */
	private JsonNode withoutShipGroupIds(GameContext game) throws IOException {
		JsonNode json = saved(game);
		json.get("entities").get("shipGroups").forEach(group -> ((ObjectNode) group).remove("id"));
		return json;
	}

	/**
	 * Every expected value is there. The sample writes IDs as numbers, and has two fields that mean
	 * nothing where they are: {@code excess} of productions that aren't ships, and a second ID of a group.
	 */
	private void assertContains(JsonNode expected, JsonNode actual, String path) {
		assertNotNull(actual, path);
		if (expected.isObject()) {
			expected.propertyStream()
					.filter(field -> !field.getKey().equals("shipGroupId"))
					.filter(field -> !field.getKey().equals("excess") || expected.get("type").asText().equals("SHIPS"))
					.forEach(field -> assertContains(field.getValue(), actual.get(field.getKey()), path + "." + field.getKey()));
		} else if (expected.isArray()) {
			assertEquals(expected.size(), actual.size(), path);
			for (int i = 0; i < expected.size(); i++) {
				assertContains(expected.get(i), actual.get(i), path + "[" + i + "]");
			}
		} else {
			assertEquals(expected.asText(), actual.asText(), path);
		}
	}

}
