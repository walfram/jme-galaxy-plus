package galaxy.plus.game;

import com.jme3.app.Application;
import com.jme3.app.state.AppState;
import com.jme3.app.state.AppStateManager;
import com.jme3.app.state.BaseAppState;
import galaxy.context.GameContext;
import galaxy.plus.menu.MainMenuViewState;
import galaxy.plus.snapshot.GalaxySnapshot;
import galaxy.race.RaceId;

import java.util.List;

/**
 * Holds the game that is being played. It is attached only while there is one, and brings the states that show it.
 */
public final class GameSessionState extends BaseAppState {
	private final GameContext game;
	private final RaceId player;
	private final List<AppState> views;

	public GameSessionState(GeneratedGame generated) {
		this(generated.start(), generated.player());
	}

	/**
	 * @param player the race of the person at the screen
	 */
	public GameSessionState(GameContext game, RaceId player) {
		this.game = game;
		this.player = player;
		GalaxySnapshot galaxy = galaxy();
		// they are updated in this order, so the camera has moved before anything is drawn
		this.views = List.of(new InputManagementState(), new StrategicCameraState(galaxy), new StrategicViewState(galaxy),
				new StrategicUiState());
	}

	/**
	 * What the player sees now.
	 */
	public GalaxySnapshot galaxy() {
		return new GalaxySnapshot(game, player);
	}

	/**
	 * Ends the game and goes back to the main menu. The game is lost, because it can't be saved yet.
	 */
	public void leave() {
		getStateManager().detach(this);
		getState(MainMenuViewState.class).setEnabled(true);
	}

	@Override
	public void stateAttached(AppStateManager stateManager) {
		stateManager.attachAll(views);
	}

	@Override
	public void stateDetached(AppStateManager stateManager) {
		views.forEach(stateManager::detach);
	}

	@Override
	protected void initialize(Application app) {
		// the game is ready
	}

	@Override
	protected void onEnable() {
		// the views show themselves
	}

	@Override
	protected void onDisable() {
		// the views hide themselves
	}

	@Override
	protected void cleanup(Application app) {
		// nothing to release
	}
}
