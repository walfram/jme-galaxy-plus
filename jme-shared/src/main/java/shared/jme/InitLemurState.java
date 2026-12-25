package shared.jme;

import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.simsilica.lemur.GuiGlobals;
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
		GuiGlobals.initialize(application);
		theme.load();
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
