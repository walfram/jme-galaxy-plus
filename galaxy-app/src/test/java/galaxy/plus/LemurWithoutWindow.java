package galaxy.plus;

import com.jme3.app.Application;
import com.simsilica.lemur.GuiGlobals;
import shared.jme.InitLemurState;

/**
 * Starts all of Lemur although there is no window, so that tests can use the mouse and the keyboard.
 */
final class LemurWithoutWindow extends InitLemurState {

	@Override
	protected void startLemur(Application application) {
		GuiGlobals.setInstance(new GuiGlobals(application) {
			@Override
			protected boolean isHeadless(Application app) {
				return false;
			}
		});
	}
}
