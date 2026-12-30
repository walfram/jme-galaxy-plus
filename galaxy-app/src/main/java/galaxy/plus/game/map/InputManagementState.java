package galaxy.plus.game.map;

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
import galaxy.plus.game.input.ClickOrDrag;
import galaxy.plus.game.input.DoubleClick;
import galaxy.plus.game.input.PanelUnderCursor;
import galaxy.plus.game.input.PanelsAside;

import java.util.Optional;

/**
 * Which keys and mouse buttons do what on the map: a click with the left button chooses a planet, dragging
 * moves the map, the right button turns and tilts it, and the wheel zooms. Clicks on panels don't get here,
 * because Lemur gives them to the panels first. What a click means depends on what the player is doing.
 */
public final class InputManagementState extends BaseAppState {
	private static final String GROUP_GALAXY = "galaxy";

	private static final FunctionId FUNC_SELECT = new FunctionId(GROUP_GALAXY, "select");
	private static final FunctionId FUNC_ROTATE = new FunctionId(GROUP_GALAXY, "rotate");
	private static final FunctionId FUNC_ZOOM = new FunctionId(GROUP_GALAXY, "zoom");
	private static final FunctionId FUNC_BACK = new FunctionId(GROUP_GALAXY, "back");

	private final MapClicks clicks;
	private final ClickOrDrag mouse = new ClickOrDrag(this::select, (from, to) -> getState(StrategicCameraState.class).drag(from, to));
	private final DoubleClick doubleClick = new DoubleClick();
	private final StateFunctionListener onSelect = (function, value, tpf) -> holdLeft(value != InputState.Off);
	private final StateFunctionListener onRotate = (function, value, tpf) -> holdRight(value != InputState.Off);
	private final AnalogFunctionListener onZoom = (function, value, tpf) -> zoom(value);
	private final StateFunctionListener onBack = (function, value, tpf) -> {
		if (value != InputState.Off) {
			back();
		}
	};

	private boolean selecting = false;
	private boolean rotating = false;
	private Optional<PanelsAside> panels = Optional.empty();
	private Vector2f lastCursor = new Vector2f();

	public InputManagementState(MapClicks clicks) {
		this.clicks = clicks;
	}

	@Override
	protected void initialize(Application app) {
		InputMapper mapper = mapper();
		// the mapper outlives this game, and would do everything twice in the next one
		if (mapper.hasMappings(FUNC_SELECT)) {
			return;
		}
		mapper.map(FUNC_SELECT, Button.MOUSE_BUTTON1);
		mapper.map(FUNC_ROTATE, Button.MOUSE_BUTTON2);
		mapper.map(FUNC_ZOOM, Axis.MOUSE_WHEEL);
		mapper.map(FUNC_BACK, KeyInput.KEY_ESCAPE);
	}

	@Override
	public void update(float tpf) {
		Vector2f cursor = cursor();
		if (!cursor.equals(lastCursor)) {
			if (rotating) {
				getState(StrategicCameraState.class).rotate(cursor.subtract(lastCursor));
			}
			mouse.move(cursor);
			doubleClick.move(cursor);
		}
		lastCursor = cursor;
		movePanels();
	}

	private void holdLeft(boolean pressed) {
		selecting = pressed;
		if (!pressed) {
			mouse.release(cursor());
		} else if (!rotating) {
			mouse.press(cursor());
		}
		// after the click, because then a second one may follow
		movePanels();
	}

	private void holdRight(boolean pressed) {
		rotating = pressed;
		movePanels();
		if (pressed) {
			mouse.cancel();
		}
	}

	/**
	 * The panels are out of the way as long as a button is down, and while a second click may follow. Otherwise the
	 * panel that opens at the first click could be in its way.
	 */
	private void movePanels() {
		boolean aside = selecting || rotating || doubleClick.isAwaited(cursor(), now());
		if (aside && panels.isEmpty()) {
			PanelsAside pushed = new PanelsAside(getApplication());
			pushed.push();
			panels = Optional.of(pushed);
		} else if (!aside) {
			panels.ifPresent(PanelsAside::takeBack);
			panels = Optional.empty();
		}
	}

	/**
	 * Over a list the wheel is for scrolling.
	 */
	private void zoom(double steps) {
		if (!new PanelUnderCursor(getApplication()).isPresent()) {
			getState(StrategicCameraState.class).zoom(steps, cursor());
		}
	}

	private void select() {
		boolean twice = doubleClick.completedBy(cursor(), now());
		clicks.click(getState(StrategicViewState.class).pickedPlanet(), twice);
	}

	private float now() {
		return getApplication().getTimer().getTimeInSeconds();
	}

	private void back() {
		clicks.back();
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
		mapper.addStateListener(onSelect, FUNC_SELECT);
		mapper.addStateListener(onRotate, FUNC_ROTATE);
		mapper.addAnalogListener(onZoom, FUNC_ZOOM);
		mapper.addStateListener(onBack, FUNC_BACK);
		mapper.activateGroup(GROUP_GALAXY);
	}

	@Override
	protected void onDisable() {
		InputMapper mapper = mapper();
		mapper.deactivateGroup(GROUP_GALAXY);
		mapper.removeStateListener(onSelect, FUNC_SELECT);
		mapper.removeStateListener(onRotate, FUNC_ROTATE);
		mapper.removeAnalogListener(onZoom, FUNC_ZOOM);
		mapper.removeStateListener(onBack, FUNC_BACK);
		selecting = false;
		rotating = false;
		mouse.cancel();
		doubleClick.forget();
		movePanels();
	}

	@Override
	protected void cleanup(Application app) {
		// the mappings stay for the next game
	}
}
