package shared.jme;

import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.simsilica.lemur.GuiGlobals;
import shared.jme.input.PromptGuiGlobals;
import shared.jme.theme.GalaxyTheme;

public class InitLemurState extends BaseAppState {

	private final GalaxyTheme theme;

	public InitLemurState() {
		this(GalaxyTheme.DARK);
	}

	public InitLemurState(GalaxyTheme theme) {
		this.theme = theme;
	}

	@Override
	protected void initialize(Application application) {
		startLemur(application);
		theme.load();
	}

	/**
	 * Tests without a window can replace this, because Lemur then leaves out the mouse, the keyboard and popups.
	 */
	protected void startLemur(Application application) {
		GuiGlobals.setInstance(new PromptGuiGlobals(application));
	}

	@Override
	protected void cleanup(Application application) {
	}

	@Override
	protected void onEnable() {
	}

	@Override
	protected void onDisable() {
	}
}
