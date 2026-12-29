package galaxy.phase;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.Diplomacy;
import galaxy.Fixtures;
import galaxy.GalaxyMap;
import galaxy.Phase;
import galaxy.Planet;
import galaxy.Race;
import galaxy.bombing.Bombing;
import galaxy.bombing.BombingResult;
import galaxy.bombing.PlanetCondition;
import galaxy.context.GameContext;
import galaxy.context.JsonGameContext;
import galaxy.context.Planets;
import galaxy.context.Productions;
import galaxy.context.Races;
import galaxy.context.ShipGroups;
import galaxy.order.SendShipGroup;
import galaxy.order.StartProduction;
import galaxy.planet.Coordinates;
import galaxy.planet.IndustryOf;
import galaxy.planet.PopulationOf;
import galaxy.planet.Resources;
import galaxy.planet.Size;
import galaxy.production.CapitalProduction;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Green owns the planet, with a population of 1000. One destroyer does a damage of 14.4.
 */
class BombingPhaseTest {

	private static final double DESTROYER_DAMAGE = 14.4;
	private static final double PRECISION = 1e-9;

	private final Race red = new Race("Red");
	private final Race green = new Race("Green");
	private final Race blue = new Race("Blue");
	private final Planet planet = planetAt(0.0);
	private final Planet nearby = planetAt(5.0);
	private final ShipGroups shipGroups = new ShipGroups();
	private final GameContext game = new GameContext(new GalaxyMap(1000.0), new Races(List.of(red, green, blue)),
			new Planets(List.of(planet, nearby)), shipGroups, new Productions());

	private final Phase bombing = new BombingPhase();

	@BeforeEach
	void setup() {
		planet.changeOwner(green);
		for (Race race : List.of(red, green, blue)) {
			race.shipTypes().add(Fixtures.destroyer());
			race.shipTypes().add(Fixtures.drone());
		}
	}

	@Test
	void should_bomb_at_war_and_report_it() {
		orbiting(red, Fixtures.destroyer(), 1);
		PlanetCondition before = new PlanetCondition(planet);

		bombing.execute(game);

		assertEquals(1000.0 - DESTROYER_DAMAGE, planet.population().value(), PRECISION);
		assertEquals(DESTROYER_DAMAGE, planet.materials().quantity(), PRECISION);
		Bombing report = game.bombings().all().getFirst();
		assertEquals(planet, report.planet());
		assertEquals(green, report.owner());
		assertEquals(red, report.bomber());
		assertEquals(DESTROYER_DAMAGE, report.damage(), PRECISION);
		assertEquals(before, report.before());
		assertEquals(new PlanetCondition(planet), report.after());
		assertEquals(BombingResult.DAMAGED, report.result());
		assertEquals(List.of(report), game.bombings().at(planet));
		assertEquals(List.of(), game.bombings().at(nearby));
	}

	@Test
	void should_not_bomb_at_peace() {
		red.declarePeaceTo(green);
		orbiting(red, Fixtures.destroyer(), 1);

		assertNoBombing();
	}

	@Test
	void guard_should_not_bomb() {
		red.declare(Diplomacy.GUARD, green);
		orbiting(red, Fixtures.destroyer(), 1);

		assertNoBombing();
	}

	@Test
	void should_not_bomb_its_own_planet() {
		orbiting(green, Fixtures.destroyer(), 1);

		assertNoBombing();
	}

	@Test
	void should_not_bomb_a_free_planet() {
		shipGroups.orbit(new ShipGroup(red, Fixtures.destroyer()), nearby);

		assertNoBombing();
	}

	@Test
	void unarmed_ships_should_not_bomb() {
		orbiting(red, Fixtures.drone(), 100);

		assertNoBombing();
	}

	@Test
	void groups_not_in_orbit_should_not_bomb() {
		shipGroups.launch(orbiting(red, Fixtures.destroyer(), 1), nearby);
		shipGroups.upgrade(orbiting(red, Fixtures.destroyer(), 1));

		assertNoBombing();
	}

	@Test
	void groups_of_a_race_should_add_up_and_the_strongest_race_go_first() {
		orbiting(red, Fixtures.destroyer(), 3);
		orbiting(blue, Fixtures.destroyer(), 2);
		orbiting(blue, Fixtures.destroyer(), 2);

		bombing.execute(game);

		List<Bombing> reports = game.bombings().all();
		assertEquals(List.of(blue, red), reports.stream().map(Bombing::bomber).toList());
		assertEquals(4 * DESTROYER_DAMAGE, reports.getFirst().damage(), PRECISION);
		assertEquals(1000.0 - 4 * DESTROYER_DAMAGE, reports.getLast().before().population(), PRECISION);
		assertEquals(1000.0 - 7 * DESTROYER_DAMAGE, planet.population().value(), PRECISION);
	}

	@Test
	void nobody_should_bomb_after_the_planet_is_wiped_out() {
		new StartProduction(green, planet, new CapitalProduction(planet)).applyTo(game);
		orbiting(red, Fixtures.destroyer(), 100);
		orbiting(blue, Fixtures.destroyer(), 200);

		bombing.execute(game);

		assertEquals(1, game.bombings().all().size());
		assertEquals(blue, game.bombings().all().getFirst().bomber());
		assertEquals(BombingResult.WIPED, game.bombings().all().getFirst().result());
		assertEquals(green, game.bombings().all().getFirst().owner());
		assertEquals(Optional.empty(), planet.owner());
		assertTrue(game.productions().atPlanet(planet).isEmpty());
	}

	@Test
	void surviving_defenders_should_not_prevent_it() {
		orbiting(red, Fixtures.destroyer(), 1);
		orbiting(green, Fixtures.destroyer(), 1);

		bombing.execute(game);

		assertEquals(1, game.bombings().all().size());
	}

	@Test
	void fleet_should_arrive_win_and_wipe_out_the_planet_in_one_turn() {
		new StartProduction(green, planet, new CapitalProduction(planet)).applyTo(game);
		orbiting(green, Fixtures.drone(), 1);
		ShipGroup fleet = new ShipGroup(red, Fixtures.destroyer(), 100);
		nearby.changeOwner(red);
		shipGroups.orbit(fleet, nearby);
		new SendShipGroup(red, fleet, nearby, planet).applyTo(game);
		Phase turn = new StandardTurn(new Random(1337));

		turn.execute(game);

		assertEquals(1, game.battles().at(planet).size());
		assertEquals(BombingResult.WIPED, game.bombings().at(planet).getFirst().result());
		assertEquals(List.of(fleet), shipGroups.atPlanet(planet));
		assertEquals(new PlanetCondition(0.0, 0.0, 0.0, 1000.0, 0.0), new PlanetCondition(planet));

		ObjectNode saved = new ObjectMapper().createObjectNode();
		game.serializeTo(saved);
		GameContext loaded = new JsonGameContext(saved).parse();
		assertEquals(Optional.empty(), loaded.planets().findById(planet.planetId()).owner());

		turn.execute(game);

		assertEquals(List.of(), game.bombings().all());
		assertEquals(0.0, planet.population().value());
	}

	private void assertNoBombing() {
		PlanetCondition before = new PlanetCondition(planet);

		bombing.execute(game);

		assertEquals(before, new PlanetCondition(planet));
		assertEquals(List.of(), game.bombings().all());
	}

	private ShipGroup orbiting(Race owner, ShipType type, int size) {
		ShipGroup group = new ShipGroup(owner, type, size);
		shipGroups.orbit(group, planet);
		return group;
	}

	private Planet planetAt(double x) {
		return new Planet(new Coordinates(x, 0.0), new Size(1000.0), new Resources(10.0), new PopulationOf(1000.0), new IndustryOf(1000.0));
	}

}
