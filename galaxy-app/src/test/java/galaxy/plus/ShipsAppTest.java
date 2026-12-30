package galaxy.plus;

import com.jme3.scene.Node;
import galaxy.Planet;
import galaxy.Race;
import galaxy.Tech;
import galaxy.cargo.Colonists;
import galaxy.cargo.Materials;
import galaxy.context.GameContext;
import galaxy.plus.game.GameOptions;
import galaxy.plus.game.GameSessionState;
import galaxy.plus.game.GeneratedGame;
import galaxy.plus.saving.PlayedGame;
import galaxy.ship.Engines;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipType;
import galaxy.state.Launched;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The ship groups at a planet, and the orders for them.
 */
class ShipsAppTest extends AppTest {

	@Test
	void should_show_the_ships_at_a_planet() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race red = game.races().playing().getFirst();
		Planet home = game.planets().all().stream().filter(planet -> planet.owner().filter(red::equals).isPresent()).findFirst().orElseThrow();
		Planet other = game.planets().all().stream().filter(planet -> !planet.equals(home)).findFirst().orElseThrow();
		ShipType drone = new ShipType("Drone", new Engines(1.0));
		ShipGroup leaving = new ShipGroup(red, drone, 3);
		game.shipGroups().orbit(new ShipGroup(red, drone, 2), home);
		game.shipGroups().orbit(leaving, home);
		game.shipGroups().launch(leaving, other);
		game.shipGroups().orbit(new ShipGroup(red, drone, 7), other);

		enter(new PlayedGame(game, generated.player()));
		waitForMap();
		onRenderThread(() -> {
			app.getStateManager().getState(GameSessionState.class).showPlanet(home.planetId());
			return true;
		});

		assertTrue(menuTexts().containsAll(List.of("Red: 2 x Drone", "Send...")));
		assertTrue(textStartingWith("Red: 3 x Drone").startsWith("Red: 3 x Drone to " + other.name()));
		assertFalse(menuTexts().contains("Red: 7 x Drone"));
		assertEquals(2, onRenderThread(() -> ((Node) app.getRootNode().getChild("ships")).getChildren().size()));
	}

	@Test
	void should_send_some_ships_and_change_the_mind() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race player = game.races().playing().getFirst();
		Planet home = homeOf(player, game);
		Planet near = game.planets().ownedBy(player).stream().filter(planet -> !planet.equals(home)).findFirst().orElseThrow();
		Planet far = homeOf(game.races().playing().getLast(), game);
		game.shipGroups().orbit(new ShipGroup(player, new ShipType("Mice", new Engines(1.0)), 5), home);
		play(game, generated);

		showPlanet(home);
		waitUntil(() -> isEnabled("Send..."));
		assertFalse(isEnabled("Let them stay"));
		clickOnStep("-", 0);
		clickOnStep("-", 0);
		clickOn("Send...");
		waitUntil(() -> menuTexts().containsAll(List.of("Send 3 x Mice", "Cancel")));
		assertFalse(menuTexts().contains("End turn"));
		assertTrue(onRenderThread(() -> !((Node) app.getRootNode().getChild("reach")).getChildren().isEmpty()));

		clickOnPlanet(far);
		waitUntil(() -> menuTexts().stream().anyMatch(text -> text.startsWith("Planet #%s is too far away".formatted(far.name()))));
		assertEquals(0, onRenderThread(() -> game.shipGroups().launched().size()));

		key(true);
		key(false);
		waitUntil(() -> menuTexts().contains("Red: 5 x Mice"));
		clickOnStep("-", 0);
		clickOnStep("-", 0);
		clickOn("Send...");
		waitUntil(() -> menuTexts().contains("Send 3 x Mice"));
		clickOnPlanet(near);
		waitUntil(() -> menuTexts().contains("End turn"));
		assertEquals(List.of(near), onRenderThread(() -> game.shipGroups().launched().stream().map(Launched::destination).toList()));
		assertTrue(isInScene("route"));
		assertFalse(isInScene("travelling ship"), "They are still at the planet");
		assertTrue(onRenderThread(() -> ((Node) app.getRootNode().getChild("reach")).getChildren().isEmpty()));

		showPlanet(home);
		waitUntil(() -> menuTexts().contains("Red: 2 x Mice"));
		clickOn(textStartingWith("Red: 3 x Mice to " + near.name()));
		waitUntil(() -> isEnabled("Let them stay"));
		clickOn("Let them stay");
		waitUntil(() -> menuTexts().contains("Red: 3 x Mice"));
		assertEquals(0, onRenderThread(() -> game.shipGroups().launched().size()));
		clickOn("Back to map");
		waitUntil(() -> menuTexts().contains("End turn"));
		assertFalse(isInScene("route"));
	}

	@Test
	void should_load_some_ships_and_unload_them() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race player = game.races().playing().getFirst();
		Planet home = homeOf(player, game);
		home.unloadMaterials(new Materials(100.0));
		game.shipGroups().orbit(new ShipGroup(player, HAULER, 5), home);
		play(game, generated);

		showPlanet(home);
		waitUntil(() -> isEnabled("Materials"));
		assertFalse(isEnabled("Unload"));
		assertFalse(isEnabled("Capital"));
		clickOnStep("-", 0);
		clickOnStep("-", 0);
		clickOnButton("Materials");
		waitUntil(() -> menuTexts().contains("Red: 2 x Hauler"));
		assertTrue(textStartingWith("Red: 3 x Hauler (").endsWith(" materials)"));

		// the loaded ones are chosen now
		waitUntil(() -> isEnabled("Unload"));
		clickOnButton("Unload");
		waitUntil(() -> menuTexts().contains("Red: 3 x Hauler"));
		assertEquals(100.0, onRenderThread(() -> home.materials().quantity()), 1e-6);
	}

	@Test
	void should_join_equal_ship_groups() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race player = game.races().playing().getFirst();
		Planet home = homeOf(player, game);
		for (int ships = 1; ships <= 3; ships++) {
			game.shipGroups().orbit(new ShipGroup(player, HAULER, ships), home);
		}
		ShipGroup loaded = new ShipGroup(player, HAULER, 1);
		loaded.load(new Materials(1.0));
		game.shipGroups().orbit(loaded, home);
		play(game, generated);

		clickOnIcon(3);
		waitUntil(() -> menuTexts().contains("Ship groups: 4"));
		// the last of the equal ones, which is gone afterwards
		clickOn("3");
		waitUntil(() -> menuTexts().contains("Planet " + home.name()));
		assertTrue(isEnabled("Join equal groups"));
		clickOnButton("Join equal groups");
		waitUntil(() -> menuTexts().containsAll(List.of("Ship groups: 2", "6", "   1.00 materials")));
		assertFalse(isEnabled("Join equal groups"));

		clickOn("View planet");
		waitUntil(() -> menuTexts().contains("Red: 6 x Hauler"));
	}

	@Test
	void should_scrap_ships_after_asking() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race player = game.races().playing().getFirst();
		Planet home = homeOf(player, game);
		double materials = home.materials().quantity();
		game.shipGroups().orbit(new ShipGroup(player, HAULER, 5), home);
		play(game, generated);

		showPlanet(home);
		waitUntil(() -> isEnabled("Scrap..."));
		clickOnStep("-", 0);
		clickOnButton("Scrap...");
		waitUntil(() -> menuTexts().stream().anyMatch(text -> text.startsWith("Scrap 4 x Hauler?")));
		assertFalse(menuTexts().contains("Upgrade"));
		clickOnButton("Keep them");
		waitUntil(() -> !menuTexts().contains("Scrap them") && menuTexts().contains("Upgrade"));

		clickOnButton("Scrap...");
		waitUntil(() -> menuTexts().contains("Scrap them"));
		clickOnStep("-", 0);
		waitUntil(() -> !menuTexts().contains("Scrap them"));
		assertEquals(1, game.shipGroups().size(), "It was about other ships, so nothing happened");

		clickOnButton("Scrap...");
		waitUntil(() -> menuTexts().contains("Scrap them"));
		clickOnButton("Scrap them");
		waitUntil(() -> menuTexts().contains("Red: 2 x Hauler"));
		assertEquals(materials + 3 * HAULER.mass(), onRenderThread(() -> home.materials().quantity()), 1e-6);
		assertFalse(menuTexts().contains("Scrap them"));

		clickOnButton("Scrap...");
		waitUntil(() -> menuTexts().contains("Scrap them"));
		clickOnButton("Scrap them");
		waitUntil(() -> menuTexts().contains("No ships here"));
		assertFalse(menuTexts().contains("Scrap..."));
	}

	@Test
	void should_upgrade_some_ships() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race player = game.races().playing().getFirst();
		player.shipTypes().add(HAULER);
		Planet home = homeOf(player, game);
		game.shipGroups().orbit(new ShipGroup(player, HAULER, 5), home);
		play(game, generated);

		showPlanet(home);
		waitUntil(() -> menuTexts().containsAll(List.of("Red: 5 x Hauler", "Engines", "Cargo", "1.00")));
		assertFalse(menuTexts().contains("Weapons"));
		assertFalse(isEnabled("Upgrade"), "Nothing has been researched yet");
		clickOnButton("Back to map");
		onRenderThread(() -> {
			player.research(Tech.ENGINES, 1.0);
			return true;
		});

		showPlanet(home);
		// 5 ships, for each half of the engines' 10 of mass
		waitUntil(() -> menuTexts().containsAll(List.of("1.00 to 2.00", "250.00")));
		clickOnStep("-", 0);
		clickOnStep("-", 0);
		waitUntil(() -> menuTexts().contains("150.00"));
		clickOnButton("Upgrade");
		waitUntil(() -> menuTexts().containsAll(List.of("Red: 2 x Hauler", "Red: 3 x Hauler, in upgrade", "2.00")));
		waitUntil(() -> !isEnabled("Send...") && !isEnabled("Upgrade"));

		clickOnButton("Back to map");
		waitUntil(() -> menuTexts().contains("End turn"));
		clickOn("End turn");
		waitUntil(() -> menuTexts().contains("Turn 1"));
		showPlanet(home);
		waitUntil(() -> menuTexts().contains("Red: 3 x Hauler"));
		waitUntil(() -> isEnabled("Send..."));
	}

	@Test
	void should_settle_a_free_planet() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race player = game.races().playing().getFirst();
		Planet free = game.planets().all().stream().filter(planet -> planet.owner().isEmpty()).findFirst().orElseThrow();
		ShipGroup settlers = new ShipGroup(player, HAULER);
		settlers.load(new Colonists(1.0));
		game.shipGroups().orbit(settlers, free);
		play(game, generated);

		showPlanet(free);
		waitUntil(() -> isEnabled("Unload"));
		assertFalse(menuTexts().contains("Production next turn"));
		float line = onRenderThread(() -> labels().stream().filter(label -> label.getText().startsWith("Red: 1 x Hauler (")).findFirst().orElseThrow().getSize().y);
		assertTrue(line < 40f, "A single line isn't stretched, but was " + line);
		clickOnButton("Unload");

		waitUntil(() -> menuTexts().contains("Production next turn"));
		assertEquals(Optional.of(player), onRenderThread(free::owner));
		assertTrue(menuTexts().contains("Red: 1 x Hauler"));
	}
}
