package galaxy.plus.settings;

import galaxy.plus.scene.DebugShapesState;
import com.jme3.app.Application;
import com.jme3.app.StatsAppState;
import com.jme3.app.state.BaseAppState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.UncheckedIOException;
import java.util.Optional;

/**
 * Holds the settings of the player and puts them into effect. Attach it after Lemur and before the first state that
 * creates widgets, because these keep the theme they were created with.
 */
public final class SettingsState extends BaseAppState {
	private static final Logger logger = LoggerFactory.getLogger(SettingsState.class);

	private final SettingsFile file;
	private PlayerSettings current;

	public SettingsState(SettingsFile file) {
		this.file = file;
		this.current = file.read();
	}

	public PlayerSettings current() {
		return current;
	}

	/**
	 * The new settings count at once, even if they can't be saved. Widgets that exist already keep their theme.
	 *
	 * @return what went wrong, or empty if they are saved
	 */
	public Optional<String> change(PlayerSettings next) {
		current = next;
		apply();
		try {
			file.write(next);
			return Optional.empty();
		} catch (UncheckedIOException problem) {
			logger.error("The settings couldn't be saved", problem);
			return Optional.of("Your settings couldn't be saved. They only last until you close the program.");
		}
	}

	private void apply() {
		current.theme().use();
		getState(DebugShapesState.class, true).setEnabled(current.showsGrid());
		StatsAppState statistics = getState(StatsAppState.class, true);
		statistics.setDisplayFps(current.showsStatistics());
		statistics.setDisplayStatView(current.showsStatistics());
	}

	@Override
	protected void initialize(Application app) {
		apply();
	}

	@Override
	protected void onEnable() {
		// they are in effect from the start
	}

	@Override
	protected void onDisable() {
		// they stay in effect
	}

	@Override
	protected void cleanup(Application app) {
		// every change is saved already
	}
}
