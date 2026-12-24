package galaxy.context;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import galaxy.Fixtures;
import galaxy.Planet;
import galaxy.Race;
import galaxy.cargo.*;
import galaxy.ship.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class ShipGroupLossesTest {

	private static final double PRECISION = 1e-9;

	private final Race race = new Race("terran");
	private final Planet planet = Fixtures.emptyPlanet();
	private final ShipGroups groups = new ShipGroups();

	@ParameterizedTest
	@MethodSource("cargoes")
	void survivors_should_keep_only_their_share_of_the_cargo(Cargo cargo) {
		ShipGroup group = orbiting(10, cargo);

		groups.lose(group, 8);

		assertEquals(2, group.groupSize());
		assertInstanceOf(cargo.getClass(), group.cargo());
		assertEquals(cargo.quantity() / 5.0, group.cargo().quantity(), PRECISION);
	}

	@ParameterizedTest
	@MethodSource("cargoes")
	void smaller_copy_should_keep_only_its_share_of_the_cargo(Cargo cargo) {
		ShipGroup copy = new ShipGroup(orbiting(10, cargo), 2);

		assertInstanceOf(cargo.getClass(), copy.cargo());
		assertEquals(cargo.quantity() / 5.0, copy.cargo().quantity(), PRECISION);
	}

	@Test
	void each_surviving_ship_should_stay_the_same() {
		ShipGroup group = orbiting(10, new Colonists(50.0));
		double mass = group.mass();
		double defence = group.defenceValue();

		groups.lose(group, 7);

		assertEquals(mass, group.mass(), PRECISION);
		assertEquals(defence, group.defenceValue(), PRECISION);
	}

	@Test
	void damaged_group_should_keep_its_id_planet_and_place() {
		ShipGroup first = orbiting(5, new EmptyCargo());
		ShipGroup second = orbiting(5, new EmptyCargo());
		ShipGroupId id = first.shipGroupId();

		groups.lose(first, 4);

		assertEquals(List.of(first, second), groups.atPlanet(planet));
		assertEquals(Optional.of(first), groups.findById(id));
	}

	@Test
	void destroyed_group_should_be_gone() {
		ShipGroup destroyed = orbiting(5, new Capital(5.0));
		ShipGroup other = orbiting(5, new EmptyCargo());

		groups.lose(destroyed, 5);

		assertEquals(List.of(other), groups.atPlanet(planet));
		assertEquals(Optional.empty(), groups.findById(destroyed.shipGroupId()));
		ArrayNode saved = JsonNodeFactory.instance.arrayNode();
		groups.serializeTo(saved);
		assertEquals(1, saved.size());
		assertEquals(other.shipGroupId().value(), saved.get(0).get("id").asText());
	}

	@ParameterizedTest
	@ValueSource(ints = {-1, 6})
	void should_refuse_impossible_losses(int ships) {
		ShipGroup group = orbiting(5, new Capital(5.0));

		assertThrows(IllegalArgumentException.class, () -> groups.lose(group, ships));

		assertEquals(5, group.groupSize());
		assertEquals(5.0, group.cargo().quantity());
	}

	@Test
	void should_refuse_losses_outside_orbit() {
		ShipGroup group = orbiting(5, new EmptyCargo());
		groups.launch(group, Fixtures.emptyPlanet());

		assertThrows(IllegalStateException.class, () -> groups.lose(group, 1));
		assertThrows(IllegalStateException.class, () -> groups.lose(group, 5));
	}

	private static Stream<Cargo> cargoes() {
		return Stream.of(new Colonists(50.0), new Capital(50.0), new Materials(50.0), new EmptyCargo());
	}

	private ShipGroup orbiting(int size, Cargo cargo) {
		ShipType type = new ShipType("hauler", new Engines(10.0), new Weapons(1, 5.0), new Shields(5.0), new CargoBay(10.0));
		ShipGroup group = new ShipGroup(new ShipGroupId(), race, type, size, new TechLevels(), cargo);
		groups.orbit(group, planet);
		return group;
	}

}
