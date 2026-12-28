package shared.jme.input;

import com.jme3.input.InputManager;
import com.simsilica.lemur.input.InputMapper;

/**
 * Tells its listeners at once when a key or button is pressed. Lemur's own mapper waits for the end of the frame, and
 * so it misses what is pressed and released within one frame, such as a tap on a touchpad.
 */
public class PromptInputMapper extends InputMapper {

	public PromptInputMapper(InputManager inputManager) {
		super(inputManager);
	}

	@Override
	protected void activate(StateGroup group) {
		super.activate(group);
		group.updateValue(getIndex(group.getPrimary(), false).getValue());
	}
}
