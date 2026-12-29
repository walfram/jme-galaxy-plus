package galaxy.order;

import galaxy.Fixtures;
import galaxy.GalaxyMap;
import galaxy.Planet;
import galaxy.Race;
import galaxy.Tech;
import galaxy.context.GameContext;
import galaxy.context.Planets;
import galaxy.context.Productions;
import galaxy.context.Races;
import galaxy.context.ShipGroups;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipGroupId;
import galaxy.state.InOrbit;
import galaxy.upgrade.HighestLevel;
import galaxy.upgrade.HighestLevels;
import galaxy.upgrade.UpgradeTarget;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UpgradePartOfGroupTest {
	private static final ShipGroupId NEW = new ShipGroupId("new");

	private final Race race = new Race("Red");
	private final Planet home = Fixtures.developedPlanet(race);
	private final ShipGroup group = new ShipGroup(race, Fixtures.gunship(), 5);
	private final GameContext game = new GameContext(new GalaxyMap(1000.0), new Races(List.of(race)), new Planets(List.of(home)),
			new ShipGroups(Map.of(group, new InOrbit(group, home))), new Productions());

	@Test
	void should_upgrade_some_and_leave_the_others_as_they_are() {
		race.research(Tech.WEAPONS, 1.0);

		upgrade(2, new HighestLevel(Tech.WEAPONS));

		ShipGroup part = game.shipGroups().findById(NEW).orElseThrow();
		assertEquals(2, part.groupSize());
		assertEquals(2.0, part.techLevels().weapons().value());
		assertEquals(3, group.groupSize());
		assertEquals(1.0, group.techLevels().weapons().value());
		// 3 of mass, half of it rebuilt, for two ships
		assertEquals(1000.0 - 30.0, home.effort().value(), 1e-9);
		assertEquals(List.of(group), game.shipGroups().atPlanet(home).stream().filter(group::equals).toList());
		assertEquals(part, game.shipGroups().upgrading().getFirst().group());
	}

	@Test
	void should_keep_the_group_when_all_are_upgraded() {
		race.research(Tech.WEAPONS, 1.0);

		upgrade(5, new HighestLevels());

		assertEquals(1, game.shipGroups().size());
		assertEquals(2.0, group.techLevels().weapons().value());
	}

	@Test
	void should_refuse_without_splitting() {
		assertThrows(IllegalStateException.class, () -> upgrade(2, new HighestLevels()), "There is nothing to improve");
		race.research(Tech.WEAPONS, 1.0);
		home.spend(1000.0);
		assertThrows(IllegalStateException.class, () -> upgrade(2, new HighestLevels()), "There is no effort left");
		home.restoreEffort();
		for (int wrong : List.of(0, 6)) {
			assertThrows(IllegalArgumentException.class, () -> upgrade(wrong, new HighestLevels()));
		}

		assertEquals(1, game.shipGroups().size());
		assertEquals(5, group.groupSize());
		assertTrue(game.shipGroups().upgrading().isEmpty());
	}

	private void upgrade(int ships, UpgradeTarget target) {
		game.give(new UpgradePartOfGroup(race, group, ships, NEW, target));
	}
}
