package galaxy.plus;

import galaxy.Planet;
import galaxy.Race;
import galaxy.Tech;
import galaxy.cargo.Materials;
import galaxy.context.GameContext;
import galaxy.plus.game.GameOptions;
import galaxy.plus.game.GeneratedGame;
import galaxy.ship.Engines;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipType;
import galaxy.state.Launched;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Fleets, and giving ships away.
 */
class FleetAppTest extends AppTest {

	@Test
	void should_form_a_fleet_and_send_it() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race player = game.races().playing().getFirst();
		Planet home = homeOf(player, game);
		Planet near = game.planets().ownedBy(player).stream().filter(planet -> !planet.equals(home)).findFirst().orElseThrow();
		game.shipGroups().orbit(new ShipGroup(player, new ShipType("Mice", new Engines(1.0)), 5), home);
		game.shipGroups().orbit(new ShipGroup(player, HAULER, 2), home);
		play(game, generated);

		showPlanet(home);
		waitUntil(() -> menuTexts().contains("In no fleet"));
		clickOnStep("-", 0);
		clickOnButton("New fleet");
		waitUntil(() -> menuTexts().containsAll(List.of("Red: 4 x Mice in Fleet 1", "Red: 1 x Mice", "Fleet 1: 4 ships")));

		typeName(onRenderThread(() -> fieldTexts().indexOf("Fleet 1")), "Strike");
		clickOnButton("Rename fleet");
		waitUntil(() -> menuTexts().contains("Strike: 4 ships"));

		clickOn("Red: 2 x Hauler");
		waitUntil(() -> menuTexts().contains("Join Strike"));
		clickOnButton("Join Strike");
		waitUntil(() -> menuTexts().contains("Strike: 6 ships"));

		tickWholeFleet();
		waitUntil(() -> menuTexts().contains("all 6"));
		clickOnButton("Send...");
		waitUntil(() -> menuTexts().contains("Send Strike"));
		clickOnPlanet(near);
		waitUntil(() -> menuTexts().contains("End turn"));
		assertEquals(List.of(near, near), onRenderThread(() -> game.shipGroups().launched().stream().map(Launched::destination).toList()));
		clickOnIcon(3);
		waitUntil(() -> menuTexts().contains("Strike"));
		clickOnIcon(3);

		showPlanet(home);
		waitUntil(() -> menuTexts().contains("Red: 1 x Mice"));
		clickOn(textStartingWith("Red: 2 x Hauler in Strike to " + near.name()));
		waitUntil(() -> isEnabled("Let them stay"));
		clickOnButton("Let them stay");
		waitUntil(() -> menuTexts().containsAll(List.of("Red: 2 x Hauler in Strike", "Red: 4 x Mice in Strike")));

		clickOnStep("-", 0);
		clickOnButton("Take out");
		waitUntil(() -> menuTexts().containsAll(List.of("In no fleet", "Red: 1 x Hauler", "Red: 1 x Hauler in Strike")));
		clickOn("Red: 4 x Mice in Strike");
		waitUntil(() -> menuTexts().contains("Strike: 5 ships"));
		clickOnButton("Break up");
		waitUntil(() -> menuTexts().contains("Red: 4 x Mice") && menuTexts().stream().noneMatch(text -> text.contains(" in Strike")));
	}

	@Test
	void should_give_orders_to_a_whole_fleet() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race player = game.races().playing().getFirst();
		Planet home = homeOf(player, game);
		home.unloadMaterials(new Materials(100.0));
		ShipGroup small = new ShipGroup(player, HAULER, 2);
		ShipGroup large = new ShipGroup(player, HAULER, 3);
		ShipType mice = new ShipType("Mice", new Engines(1.0));
		ShipGroup guard = new ShipGroup(player, mice, 4);
		player.shipTypes().add(HAULER);
		player.shipTypes().add(mice);
		player.research(Tech.ENGINES, 0.5);
		for (ShipGroup group : List.of(small, large, guard)) {
			game.shipGroups().orbit(group, home);
			game.shipGroups().joinFleet(group, group == guard ? "Guard" : "Convoy");
		}
		play(game, generated);

		showPlanet(home);
		waitUntil(() -> menuTexts().containsAll(List.of("Convoy: 5 ships", "Whole fleet")));
		assertFalse(menuTexts().contains("all 5"));
		tickWholeFleet();
		waitUntil(() -> menuTexts().contains("all 5"));
		assertFalse(isEnabled("Take out"));

		clickOnButton("Materials");
		waitUntil(() -> menuTexts().contains("Undo loading Convoy"));
		assertTrue(onRenderThread(() -> small.cargo().quantity() > 0.0 && large.cargo().quantity() > 0.0));
		assertTrue(menuTexts().contains("all 5"), "The box stays ticked");
		clickOnButton("Unload");
		waitUntil(() -> menuTexts().contains("Undo unloading Convoy"));
		assertEquals(0.0, onRenderThread(() -> small.cargo().quantity() + large.cargo().quantity()));

		clickOnButton("Upgrade");
		waitUntil(() -> menuTexts().contains("Undo upgrading Convoy"));
		assertTrue(onRenderThread(() -> small.techLevels().engines().value() > 1.0 && large.techLevels().engines().value() > 1.0));
		clickOnButton("Undo upgrading Convoy");
		waitUntil(() -> menuTexts().contains("Undo unloading Convoy"));

		clickOn("Red: 4 x Mice in Guard");
		waitUntil(() -> menuTexts().contains("Guard: 4 ships") && !menuTexts().contains("all 5"));
		assertFalse(menuTexts().contains("all 4"), "Another fleet is another choice");
		tickWholeFleet();
		waitUntil(() -> menuTexts().contains("all 4"));
		clickOnButton("Join Convoy");
		waitUntil(() -> menuTexts().contains("Convoy: 9 ships"));

		tickWholeFleet();
		waitUntil(() -> menuTexts().contains("all 9"));
		clickOnButton("Scrap...");
		waitUntil(() -> menuTexts().contains("Scrap them"));
		assertTrue(textStartingWith("Scrap Convoy (9 ships)?").contains("materials"));
		clickOnButton("Scrap them");
		waitUntil(() -> menuTexts().containsAll(List.of("No ships here", "Undo scrapping Convoy")));
	}

	private void tickWholeFleet() throws Exception {
		clickOnBox("Whole fleet");
	}

	@Test
	void should_give_ships_and_a_fleet_away() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race player = game.races().playing().getFirst();
		Planet foreign = homeOf(game.races().playing().getLast(), game);
		game.shipGroups().orbit(new ShipGroup(player, new ShipType("Mice", new Engines(1.0)), 5), foreign);
		play(game, generated);

		showPlanet(foreign);
		waitUntil(() -> isEnabled("Give..."));
		clickOnStep("-", 0);
		clickOnButton("Give...");
		waitUntil(() -> menuTexts().containsAll(List.of("Green (War)", "Keep them")));
		clickOnButton("Keep them");
		waitUntil(() -> !menuTexts().contains("Green (War)"));

		clickOnButton("Give...");
		waitUntil(() -> menuTexts().contains("Green (War)"));
		clickOnButton("Green (War)");
		waitUntil(() -> menuTexts().containsAll(List.of("Red: 1 x Mice", "Green: 4 x Mice")));

		clickOnButton("New fleet");
		waitUntil(() -> menuTexts().contains("Fleet 1: 1 ship"));
		tickWholeFleet();
		waitUntil(() -> menuTexts().contains("all 1"));
		clickOnButton("Give...");
		waitUntil(() -> menuTexts().contains("Give Fleet 1 (1 ship) away? They change owner at once, with cargo and design."));
		clickOnButton("Green (War)");
		// nobody is left to see the planet
		waitUntil(() -> menuTexts().contains("End turn"));
		assertTrue(onRenderThread(() -> game.shipGroups().all().stream().noneMatch(state -> state.group().owner().equals(player))));
	}
}
