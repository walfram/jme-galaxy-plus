package galaxy.plus;

import com.jme3.app.FlyCamAppState;
import com.jme3.app.StatsAppState;
import com.jme3.input.MouseInput;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The main menu, the settings and the options of a new game.
 */
class MenuAppTest extends AppTest {

	@Test
	void should_prepare_the_scene() throws Exception {
		assertTrue(onRenderThread(() -> app.getStateManager().getState(FlyCamAppState.class) == null));
		assertEquals(2, onRenderThread(() -> app.getRootNode().getLocalLightList().size()));
		Node debug = onRenderThread(() -> (Node) app.getRootNode().getChild("debug"));
		assertTrue(onRenderThread(() -> debug.getChild("debug-grid") != null && debug.getChild("axes node") != null));
	}

	@Test
	void should_show_the_menu_in_the_middle() throws Exception {
		waitForMenu();
		Vector3f title = middleOf("Galaxy Plus");
		assertEquals(640f, title.x, 1f);
	}

	@Test
	void should_not_continue_a_game_that_does_not_exist() throws Exception {
		waitForMenu();
		clickOn("Continue game");
		assertEquals(MENU, menuTexts());
	}

	@Test
	void should_change_the_settings_and_keep_them() throws Exception {
		waitForMenu();
		assertTrue(isInScene("debug"));
		assertTrue(showsStatistics());
		clickOn("Settings");
		waitUntil(() -> menuTexts().containsAll(List.of("Theme", "Dark", "Light", "Back")));
		assertFalse(isEnabled("Dark"));

		clickOn("Light");
		waitUntil(() -> isEnabled("Dark"));
		assertTrue(hasDarkText("Back"));
		clickOnBox("Grid and arrows");
		waitUntil(() -> !isInScene("debug"));
		clickOnBox("Statistics of the engine");
		waitUntil(() -> !showsStatistics());
		key(true);
		key(false);
		waitForMenu();
		assertTrue(hasDarkText("Exit"));

		stop();
		startWithoutWindow();
		waitForMenu();
		assertTrue(hasDarkText("Exit"));
		assertFalse(isInScene("debug"));
		assertFalse(showsStatistics());

		// a folder where the file should be
		Files.delete(folder.resolve("settings.json"));
		Files.createDirectory(folder.resolve("settings.json"));
		clickOn("Settings");
		waitUntil(() -> menuTexts().contains("Back"));
		clickOn("Dark");
		waitUntil(() -> menuTexts().contains("Your settings couldn't be saved. They only last until you close the program."));
		clickOn("Back");
		waitForMenu();
		assertFalse(hasDarkText("Exit"));
	}

	private boolean showsStatistics() throws Exception {
		return onRenderThread(() -> app.getStateManager().getState(StatsAppState.class).getFpsText().getCullHint() != Spatial.CullHint.Always);
	}

	/**
	 * As in the light theme. Lemur doesn't tell the style of a button that has the default one.
	 */
	private boolean hasDarkText(String button) throws Exception {
		return onRenderThread(() -> labels().stream().filter(label -> button.equals(label.getText())).findFirst().orElseThrow().getColor().r < 0.5f);
	}

	@Test
	void should_choose_the_options_of_a_new_game_and_start_it() throws Exception {
		waitForMenu();
		clickOn("New game");
		waitUntil(() -> menuTexts().containsAll(List.of("Number of races", "5", "Planets per race", "10", "Start", "Cancel")));

		// the first spinner is for the races
		clickOn("+");
		waitUntil(() -> menuTexts().contains("6"));
		for (int i = 0; i < 6; i++) {
			clickOn("-");
		}
		waitUntil(() -> menuTexts().contains("2"));

		clickOn("Start");
		waitUntil(() -> planets().size() == 20);
		assertTrue(menuTexts().equals(MAP), "Nothing but the top menu covers the map");
	}

	@Test
	void should_warn_that_a_new_game_replaces_the_saved_one() throws Exception {
		startGame();
		key(true);
		key(false);
		waitForMenu(0);
		clickOn("New game");
		waitUntil(() -> menuTexts().contains("This replaces your saved game, which is in turn 0."));
		clickOn("Cancel");
		waitForMenu(0);
	}

	@Test
	void should_go_back_to_the_menu_and_start_another_game() throws Exception {
		startGame();
		key(true);
		key(false);
		waitForMenu(0);
		assertTrue(planets().isEmpty());

		startGame();
		Vector3f grabbed = groundAt(700, 300);
		move(700, 300, 0);
		button(MouseInput.BUTTON_LEFT, true, 700, 300);
		move(760, 350, 0);
		assertClose(grabbed, groundAt(760, 350));
	}

	@Test
	void should_go_back_to_the_menu() throws Exception {
		waitForMenu();
		clickOn("New game");
		waitUntil(() -> menuTexts().contains("Cancel"));
		clickOn("Cancel");
		waitForMenu();

		clickOn("New game");
		waitUntil(() -> menuTexts().contains("Cancel"));
		key(true);
		key(false);
		waitForMenu();
	}

	@Test
	void should_exit() throws Exception {
		waitForMenu();
		clickOn("Exit");
		waitUntil(() -> !app.getContext().isCreated());
		assertFalse(app.getContext().isCreated());
	}
}
