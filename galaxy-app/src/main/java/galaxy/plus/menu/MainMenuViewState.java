package galaxy.plus.menu;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.input.KeyInput;
import com.jme3.scene.Node;
import com.simsilica.lemur.GuiGlobals;
import com.simsilica.lemur.input.FunctionId;
import com.simsilica.lemur.input.InputMapper;
import com.simsilica.lemur.input.InputState;
import com.simsilica.lemur.input.StateFunctionListener;
import galaxy.plus.game.GameOptions;
import galaxy.plus.game.GameSessionState;
import galaxy.plus.game.GeneratedGame;
import galaxy.plus.saving.Autosave;
import galaxy.plus.saving.PlayedGame;
import galaxy.plus.saving.SaveSlot;
import galaxy.plus.saving.StartOffer;
import galaxy.plus.saving.UnreadableSave;
import galaxy.plus.settings.SettingsState;
import galaxy.plus.widgets.CentredControl;
import galaxy.plus.widgets.Window;
import jme3utilities.math.noise.Generator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;

/**
 * The first thing the player sees: the main menu, or in its place the options of a new game or the settings.
 */
public final class MainMenuViewState extends BaseAppState {
	private static final Logger logger = LoggerFactory.getLogger(MainMenuViewState.class);

	private static final String GROUP_MENU = "main-menu";
	private static final FunctionId FUNC_BACK = new FunctionId(GROUP_MENU, "back");

	private final SaveSlot slot;
	private StartOffer offer = new StartOffer();
	private final Generator seeds = new Generator();
	private final Node menuNode = new Node("main-menu");
	private final StateFunctionListener onBack = (function, value, tpf) -> {
		if (value == InputState.Positive) {
			showMenu();
		}
	};

	/**
	 * @param slot keeps the game that can be continued
	 */
	public MainMenuViewState(SaveSlot slot) {
		this.slot = slot;
	}

	@Override
	protected void initialize(Application app) {
		GuiGlobals.getInstance().getInputMapper().map(FUNC_BACK, KeyInput.KEY_ESCAPE);
	}

	@Override
	protected void onEnable() {
		((SimpleApplication) getApplication()).getGuiNode().attachChild(menuNode);
		InputMapper mapper = GuiGlobals.getInstance().getInputMapper();
		mapper.addStateListener(onBack, FUNC_BACK);
		mapper.activateGroup(GROUP_MENU);
		offer = readOffer();
		showMenu();
	}

	private StartOffer readOffer() {
		try {
			return slot.read().map(StartOffer::new).orElseGet(StartOffer::new);
		} catch (UnreadableSave problem) {
			return new StartOffer(problem);
		}
	}

	@Override
	protected void onDisable() {
		menuNode.removeFromParent();
		InputMapper mapper = GuiGlobals.getInstance().getInputMapper();
		mapper.removeStateListener(onBack, FUNC_BACK);
		mapper.deactivateGroup(GROUP_MENU);
	}

	private void showMenu() {
		show(new MainMenuWidget(offer, this::resume, this::showNewGame, () -> showSettings(Optional.empty()), getApplication()::stop));
	}

	private void showNewGame() {
		show(new NewGameWidget(offer.warning(), this::start, this::showMenu));
	}

	/**
	 * @param problem with the last change, if there was one
	 */
	private void showSettings(Optional<String> problem) {
		SettingsState settings = getState(SettingsState.class, true);
		// a new widget, so that it has the new theme
		show(new SettingsWidget(settings.current(), problem, next -> showSettings(settings.change(next)), this::showMenu));
	}

	private void show(Window window) {
		window.addControl(new CentredControl(getApplication().getCamera()));
		menuNode.detachAllChildren();
		menuNode.attachChild(window);
	}

	private void start(GameOptions options) {
		GeneratedGame game = new GeneratedGame(options, seeds.nextLong());
		logger.info("Starting {}", game);
		play(new PlayedGame(game.start(), game.player()), new Autosave(slot));
	}

	private void resume(PlayedGame saved) {
		logger.info("Continuing in turn {}", saved.turn());
		play(saved, new Autosave(slot, saved));
	}

	private void play(PlayedGame game, Autosave autosave) {
		getStateManager().attach(new GameSessionState(game, autosave, () -> setEnabled(true)));
		setEnabled(false);
	}

	@Override
	protected void cleanup(Application app) {
		menuNode.detachAllChildren();
	}
}
