package galaxy.plus;

import com.jme3.math.Vector3f;
import com.simsilica.lemur.Label;
import galaxy.Planet;
import galaxy.Product;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.plus.game.GameOptions;
import galaxy.plus.game.GeneratedGame;
import galaxy.plus.scene.MapPosition;
import galaxy.ship.CargoBay;
import galaxy.ship.Engines;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipType;
import galaxy.ship.TechLevels;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The icons over the map and the windows they open.
 */
class TopMenuAppTest extends AppTest {

	@Test
	void should_name_the_icon_under_the_mouse() throws Exception {
		startGame();
		click(640, 400);
		waitUntil(() -> menuTexts().contains("View planet"));
		for (String name : List.of("Planet list", "Create ship design", "Ship designs", "Ship groups", "Report of the last turn")) {
			assertFalse(menuTexts().contains(name));
		}

		clickOnIcon(0);
		waitUntil(() -> menuTexts().contains("Planet list"));
		assertTrue(menuTexts().contains("View planet"), "A click on the menu isn't one on the map");

		move(640, 400, 0);
		waitUntil(() -> !menuTexts().contains("Planet list"));
	}

	@Test
	void should_find_planets_in_the_list() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race player = game.races().playing().getFirst();
		Planet foreign = game.planets().ownedBy(game.races().playing().getLast()).getFirst();
		game.shipGroups().orbit(new ShipGroup(player, new ShipType("Mice", new Engines(1.0))), foreign);
		play(game, generated);

		clickOnIcon(0);
		waitUntil(() -> menuTexts().contains("Planets: " + game.planets().ownedBy(player).size()));
		assertFalse(menuTexts().contains("Green"));
		assertTrue(menuTexts().stream().anyMatch(text -> text.strip().startsWith("Capital: +")));

		float height = cameraLocation().y;
		Vector3f title = middleOf("Population");
		move((int) title.x, (int) title.y, 120);
		// on its text, because the rest of its width takes no clicks
		Vector3f others = onRenderThread(() -> labels().stream().filter(label -> "Planets of others too".equals(label.getText())).findFirst().orElseThrow()
				.getWorldTranslation().add(40f, -12f, 0f));
		click((int) others.x, (int) others.y);
		waitUntil(() -> menuTexts().contains("Planets: " + (game.planets().ownedBy(player).size() + 1)));
		assertEquals(height, cameraLocation().y, 0.01f, "The wheel is for the list there");

		clickOn(foreign.name());
		waitUntil(() -> menuTexts().contains("Planet " + foreign.name()));
		assertTrue(isMarked());
		assertClose(new MapPosition(foreign.coordinates()).vector(), groundAt(640, 400));

		// the planet closes first, then the list
		key(true);
		key(false);
		waitUntil(() -> !menuTexts().contains("View planet"));
		assertTrue(menuTexts().contains("Population"));
		key(true);
		key(false);
		waitUntil(() -> menuTexts().equals(MAP));

		clickOnIcon(0);
		waitUntil(() -> menuTexts().contains("Population"));
		clickOnIcon(0);
		waitUntil(() -> !menuTexts().contains("Population"));
	}

	@Test
	void should_find_ships_in_the_list() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race player = game.races().playing().getFirst();
		Planet home = homeOf(player, game);
		play(game, generated);

		clickOnIcon(3);
		waitUntil(() -> menuTexts().contains("No ships"));
		clickOn("Close");
		waitUntil(() -> menuTexts().equals(MAP));

		// slow, because almost all of it is cargo bay
		ShipGroup snail = new ShipGroup(player, new ShipType("Snail", new Engines(1.0), new CargoBay(99.0)), 1);
		game.shipGroups().orbit(new ShipGroup(player, HAULER, 5), home);
		game.shipGroups().orbit(snail, home);
		game.shipGroups().launch(snail, homeOf(game.races().playing().getLast(), game));
		clickOn("End turn");
		waitUntil(() -> menuTexts().contains("Turn 1"));

		// the lists are in the same corner, so only one is open
		clickOnIcon(0);
		waitUntil(() -> menuTexts().contains("Population"));
		clickOnIcon(3);
		waitUntil(() -> menuTexts().containsAll(List.of("Ship groups: 2", "Hauler", "On the way")));
		assertFalse(menuTexts().contains("Population"));

		clickOn("Snail");
		waitUntil(this::isMarked);
		assertFalse(menuTexts().contains("View planet"));
		Vector3f before = ring();
		assertClose(before, groundAt(640, 400));
		clickOn("End turn");
		waitUntil(() -> menuTexts().contains("Turn 2"));
		assertTrue(before.distance(ring()) > 0.1f, "The ring follows the ships");
		key(true);
		key(false);
		waitUntil(() -> menuTexts().equals(List.of("Turn 2", "Undo", "End turn")));
		assertFalse(isMarked());

		// at home there are others too, but the chosen ones stay chosen
		ShipGroup mice = new ShipGroup(player, new ShipType("Mice", new Engines(1.0)), 7);
		game.shipGroups().orbit(mice, home);
		clickOn("End turn");
		waitUntil(() -> menuTexts().contains("Turn 3"));
		clickOnIcon(3);
		waitUntil(() -> menuTexts().contains("Mice"));
		clickOn("Mice");
		waitUntil(() -> menuTexts().contains("Planet " + home.name()));
		assertClose(new MapPosition(home.coordinates()).vector(), groundAt(640, 400));
		clickOn("View planet");
		waitUntil(() -> isEnabled("Send..."));
		assertEquals("7", fieldTexts().getFirst());
	}

	private Vector3f ring() throws Exception {
		return onRenderThread(() -> app.getRootNode().getChild("selection").getWorldTranslation().clone());
	}

	@Test
	void should_make_peace_and_give_votes_away() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race player = game.races().playing().getFirst();
		Race other = game.races().playing().getLast();
		play(game, generated);

		clickOnIcon(5);
		waitUntil(() -> menuTexts().containsAll(List.of("Diplomacy", "Click on a race to decide about it.")));
		assertFalse(isEnabled("Peace"));
		assertFalse(isEnabled("Give votes"));

		clickOn(other.raceId().value());
		waitUntil(() -> isEnabled("Peace"));
		assertFalse(isEnabled("War"));
		clickOnButton("Peace");
		waitUntil(() -> isEnabled("War"));
		assertFalse(isEnabled("Peace"));
		assertFalse(onRenderThread(() -> player.atWarWith(other)));
		assertTrue(onRenderThread(() -> other.atWarWith(player)));

		clickOnButton("Give votes");
		waitUntil(() -> !isEnabled("Give votes"));
		assertEquals(other.raceId(), onRenderThread(player::votesFor));
		clickOn("Undo");
		waitUntil(() -> isEnabled("Give votes"));
		assertFalse(isEnabled("Peace"), "Only the last order is taken back");

		clickOn("End turn");
		waitUntil(() -> menuTexts().contains("Turn 1"));
		assertTrue(menuTexts().contains("Diplomacy"));
		key(true);
		key(false);
		waitUntil(() -> !menuTexts().contains("Diplomacy"));
	}

	@Test
	void should_create_a_science_research_it_and_remove_it() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race player = game.races().playing().getFirst();
		Planet home = homeOf(player, game);
		play(game, generated);

		clickOnIcon(6);
		waitUntil(() -> menuTexts().containsAll(List.of("New science", "Create")));
		assertFalse(isEnabled("Copy"));
		assertFalse(isEnabled("Remove"));
		clickOnButton("Create");
		waitUntil(() -> menuTexts().contains("Type a name first"));

		typeName(0, "Fleet tech");
		// more engines, no cargo
		clickOnStep("+", 0);
		clickOnStep("-", 3);
		clickOnButton("Create");
		waitUntil(() -> menuTexts().containsAll(List.of("Fleet tech", "50.0%", "25.0%", "0.0%")));
		assertFalse(menuTexts().contains("Type a name first"));
		assertEquals(List.of("", "1", "1", "1", "1"), onRenderThread(this::fieldTexts));
		clickOnButton("Copy");
		waitUntil(() -> fieldTexts().equals(List.of("", "2", "1", "1", "0")));
		typeName(0, "Fleet tech");
		clickOnButton("Create");
		waitUntil(() -> menuTexts().contains("Science Fleet tech is already defined"));

		showPlanet(home);
		waitUntil(() -> menuTexts().contains("Production next turn"));
		clickOn(textStartingWith("Research Fleet tech: +"));
		waitUntil(() -> menuTexts().contains("Research Fleet tech"));
		clickOnButton("Back to map");
		waitUntil(() -> menuTexts().contains("New science"));
		assertFalse(isEnabled("Remove"), "A planet researches it");
		clickOn("End turn");
		waitUntil(() -> menuTexts().contains("Turn 1"));
		TechLevels levels = onRenderThread(player::techLevels);
		assertEquals(2.0 * (levels.weapons().value() - 1.0), levels.engines().value() - 1.0, 1e-9);
		assertEquals(1.0, levels.cargo().value());

		showPlanet(home);
		waitUntil(() -> menuTexts().contains("Production next turn"));
		clickOn(textStartingWith("Materials: +"));
		waitUntil(() -> product(home, game).equals(new Product.RawMaterials()));
		clickOnButton("Back to map");
		waitUntil(() -> isEnabled("Remove"));
		clickOnButton("Remove");
		waitUntil(() -> !menuTexts().contains("Fleet tech"));
		assertEquals(0, onRenderThread(player.sciences()::size));
		clickOn("Undo");
		waitUntil(() -> menuTexts().contains("Fleet tech"));
		key(true);
		key(false);
		waitUntil(() -> !menuTexts().contains("Sciences") && !menuTexts().contains("New science"));
	}

	@Test
	void should_choose_a_line_with_a_click_beside_its_text() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Planet home = homeOf(game.races().playing().getFirst(), game);
		play(game, generated);
		showPlanet(home);
		waitUntil(() -> menuTexts().contains("Production next turn"));

		String line = textStartingWith("Materials: +");
		Vector3f end = onRenderThread(() -> {
			Label label = labels().stream().filter(shown -> line.equals(shown.getText())).findFirst().orElseThrow();
			return label.getWorldTranslation().add(label.getSize().x - 5f, -label.getSize().y / 2f, 0f);
		});
		click((int) end.x, (int) end.y);
		waitUntil(() -> product(home, game).equals(new Product.RawMaterials()));
	}
}
