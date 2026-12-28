package shared.jme.input;

import com.jme3.app.Application;
import com.simsilica.lemur.GuiGlobals;
import com.simsilica.lemur.input.InputMapper;

/**
 * Lemur with a {@link PromptInputMapper}. Only Lemur's own keys, to move between fields, still use the other mapper.
 */
public class PromptGuiGlobals extends GuiGlobals {
	private final InputMapper mapper;

	public PromptGuiGlobals(Application app) {
		super(app);
		// listens after the panels, so it only gets the clicks that they leave
		this.mapper = new PromptInputMapper(app.getInputManager());
	}

	@Override
	public InputMapper getInputMapper() {
		return mapper;
	}
}
