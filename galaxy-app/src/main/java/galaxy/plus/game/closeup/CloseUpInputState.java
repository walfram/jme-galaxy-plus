package galaxy.plus.game.closeup;

import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.input.KeyInput;
import com.jme3.math.Vector2f;
import com.simsilica.lemur.GuiGlobals;
import com.simsilica.lemur.input.AnalogFunctionListener;
import com.simsilica.lemur.input.Axis;
import com.simsilica.lemur.input.Button;
import com.simsilica.lemur.input.FunctionId;
import com.simsilica.lemur.input.InputMapper;
import com.simsilica.lemur.input.InputState;
import com.simsilica.lemur.input.StateFunctionListener;
import galaxy.plus.game.command.Views;
import galaxy.plus.game.input.PanelUnderCursor;
import galaxy.plus.game.input.PanelsAside;

import java.util.Optional;

/**
 * Which keys and mouse buttons do what at a planet and in ship design: dragging with the left or the right button turns and tilts the
 * view, the wheel zooms unless the mouse is over a panel, and Escape goes back to the map.
 */
public final class CloseUpInputState extends BaseAppState {
	private static final String GROUP_CLOSE_UP = "close-up";

	private static final FunctionId FUNC_ROTATE = new FunctionId(GROUP_CLOSE_UP, "rotate");
	private static final FunctionId FUNC_ZOOM = new FunctionId(GROUP_CLOSE_UP, "zoom");
	private static final FunctionId FUNC_BACK = new FunctionId(GROUP_CLOSE_UP, "back");

	private final Views views;
	private final StateFunctionListener onRotate = (function, value, tpf) -> hold(value != InputState.Off);
	private final AnalogFunctionListener onZoom = (function, value, tpf) -> zoom(value);
	private final StateFunctionListener onBack = (function, value, tpf) -> {
		if (value != InputState.Off) {
			back();
		}
	};

	// out of the way as long as a button is down
	private Optional<PanelsAside> panels = Optional.empty();
	private Vector2f lastCursor = new Vector2f();

	public CloseUpInputState(Views views) {
		this.views = views;
	}

	@Override
	protected void initialize(Application app) {
		InputMapper mapper = mapper();
		// the mapper outlives this game, and would do everything twice in the next one
		if (mapper.hasMappings(FUNC_ROTATE)) {
			return;
		}
		mapper.map(FUNC_ROTATE, Button.MOUSE_BUTTON1);
		mapper.map(FUNC_ROTATE, Button.MOUSE_BUTTON2);
		mapper.map(FUNC_ZOOM, Axis.MOUSE_WHEEL);
		mapper.map(FUNC_BACK, KeyInput.KEY_ESCAPE);
	}

	@Override
	public void update(float tpf) {
		Vector2f cursor = cursor();
		if (panels.isPresent() && !cursor.equals(lastCursor)) {
			getState(CloseUpCameraState.class).rotate(cursor.subtract(lastCursor));
		}
		lastCursor = cursor;
	}

	private void back() {
		views.showMap();
	}

	private void zoom(double steps) {
		if (!new PanelUnderCursor(getApplication()).isPresent()) {
			getState(CloseUpCameraState.class).zoom(steps);
		}
	}

	private void hold(boolean pressed) {
		if (pressed && panels.isEmpty()) {
			PanelsAside pushed = new PanelsAside(getApplication());
			pushed.push();
			panels = Optional.of(pushed);
			lastCursor = cursor();
		} else if (!pressed) {
			panels.ifPresent(PanelsAside::takeBack);
			panels = Optional.empty();
		}
	}

	/**
	 * A copy, because the engine changes its own.
	 */
	private Vector2f cursor() {
		return getApplication().getInputManager().getCursorPosition().clone();
	}

	private InputMapper mapper() {
		return GuiGlobals.getInstance().getInputMapper();
	}

	@Override
	protected void onEnable() {
		lastCursor = cursor();
		InputMapper mapper = mapper();
		mapper.addStateListener(onRotate, FUNC_ROTATE);
		mapper.addAnalogListener(onZoom, FUNC_ZOOM);
		mapper.addStateListener(onBack, FUNC_BACK);
		mapper.activateGroup(GROUP_CLOSE_UP);
	}

	@Override
	protected void onDisable() {
		InputMapper mapper = mapper();
		mapper.deactivateGroup(GROUP_CLOSE_UP);
		mapper.removeStateListener(onRotate, FUNC_ROTATE);
		mapper.removeAnalogListener(onZoom, FUNC_ZOOM);
		mapper.removeStateListener(onBack, FUNC_BACK);
		hold(false);
	}

	@Override
	protected void cleanup(Application app) {
		// the mappings stay for the next game
	}
}
