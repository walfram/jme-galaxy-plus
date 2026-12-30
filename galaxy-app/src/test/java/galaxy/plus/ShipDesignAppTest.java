package galaxy.plus;

import com.jme3.input.KeyInput;
import com.jme3.math.Vector3f;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.plus.game.GameOptions;
import galaxy.plus.game.GeneratedGame;
import galaxy.plus.saving.PlayedGame;
import galaxy.ship.Engines;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Designing ships, and the list of designs.
 */
class ShipDesignAppTest extends AppTest {

	@Test
	void should_design_a_ship() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race player = game.races().playing().getFirst();
		int before = player.shipTypes().size();
		enter(new PlayedGame(game, generated.player()));
		waitUntil(() -> menuTexts().equals(MAP));
		clickOnIcon(1);
		waitUntil(() -> menuTexts().containsAll(List.of("New ship design", "Give the design a name", "With your tech levels")));
		assertTrue(planets().isEmpty());
		assertTrue(isInScene("nozzle") && isInScene("debug"));
		assertFalse(isInScene("barrels"));
		clickOn("Save design");
		assertEquals(before, player.shipTypes().size(), "The button is disabled");

		Vector3f location = cameraLocation();
		Vector3f name = fieldMiddle(0);
		click((int) name.x, (int) name.y);
		type("Mice");
		waitUntil(() -> !menuTexts().contains("Give the design a name"));
		// the first is for the engines, the second for the guns
		clickOnStep("+", 1);
		waitUntil(() -> menuTexts().contains("Guns need a caliber of at least 1"));
		clickOnStep("+", 2);
		waitUntil(() -> isInScene("barrels"));
		waitUntil(() -> menuTexts().containsAll(List.of("Mass", "2.00")));
		assertEquals(location, cameraLocation(), "Typing and clicking don't move the camera");

		clickOn("Save design");
		waitUntil(() -> menuTexts().contains("Mice is saved"));
		assertEquals(before + 1, player.shipTypes().size());
		assertEquals(1, player.shipType("Mice").weapons().guns());
		clickOn("Save design");
		waitUntil(() -> menuTexts().contains("Ship type Mice is already defined"));

		key(true);
		key(false);
		waitUntil(() -> menuTexts().equals(MAP));
		assertFalse(isInScene("nozzle"));
		assertFalse(planets().isEmpty());

		clickOnIcon(1);
		waitUntil(() -> isInScene("barrels"));
		clickOn("Back to map");
		waitUntil(() -> menuTexts().contains("Turn 0"));
	}

	@Test
	void should_look_at_ship_designs_copy_and_remove_them() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race player = game.races().playing().getFirst();
		player.shipTypes().all().forEach(player.shipTypes()::remove);
		play(game, generated);

		clickOnIcon(2);
		waitUntil(() -> menuTexts().contains("No ship designs yet"));
		assertFalse(isInScene("nozzle"));
		assertFalse(menuTexts().contains("With your tech levels"));
		clickOn("Back to map");
		waitUntil(() -> menuTexts().contains("End turn"));

		ShipType mice = new ShipType("Mice", new Engines(2.5));
		player.shipTypes().add(HAULER);
		player.shipTypes().add(mice);
		game.shipGroups().orbit(new ShipGroup(player, HAULER, 5), homeOf(player, game));
		clickOnIcon(2);
		waitUntil(() -> menuTexts().containsAll(List.of("Hauler: 5 ships", "Mice", "With your tech levels")));
		assertTrue(isInScene("nozzle"));
		assertFalse(isEnabled("Remove"), "There are such ships");

		clickOn("Mice");
		waitUntil(() -> isEnabled("Remove"));
		assertTrue(menuTexts().contains("2.50"));
		clickOn("Copy...");
		waitUntil(() -> menuTexts().containsAll(List.of("New ship design", "Give the design a name")));
		assertTrue(onRenderThread(() -> fieldTexts().contains("2.5")));
		clickOn("Back to map");
		waitUntil(() -> menuTexts().contains("End turn"));

		clickOnIcon(2);
		waitUntil(() -> isEnabled("Remove"));
		clickOn("Remove");
		waitUntil(() -> !menuTexts().contains("Mice"));
		assertEquals(List.of(HAULER), player.shipTypes().all());
		assertTrue(menuTexts().contains("Hauler"), "The other one is chosen now");
	}

	@Test
	void should_rename_a_ship_design() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race player = game.races().playing().getFirst();
		player.shipTypes().all().forEach(player.shipTypes()::remove);
		player.shipTypes().add(HAULER);
		player.shipTypes().add(new ShipType("Mice", new Engines(2.5)));
		game.shipGroups().orbit(new ShipGroup(player, HAULER, 5), homeOf(player, game));
		play(game, generated);

		clickOnIcon(2);
		waitUntil(() -> menuTexts().containsAll(List.of("Hauler: 5 ships", "Mice", "Rename")));
		typeName(0, "Mice");
		clickOnButton("Rename");
		waitUntil(() -> menuTexts().contains("Ship type Mice is already defined with a different design"));
		typeName(0, "Truck");
		press(KeyInput.KEY_RETURN);
		// it is behind the other one now, and still chosen
		waitUntil(() -> menuTexts().containsAll(List.of("Truck: 5 ships", "Truck", "Mice")));
		assertEquals(List.of("Truck"), onRenderThread(this::fieldTexts));
		assertEquals("Truck", onRenderThread(() -> game.shipGroups().all().getFirst().group().type().name()));
	}
}
