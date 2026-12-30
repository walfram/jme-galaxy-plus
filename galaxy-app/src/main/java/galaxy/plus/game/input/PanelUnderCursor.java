package galaxy.plus.game.input;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.collision.CollisionResult;
import com.jme3.collision.CollisionResults;
import com.jme3.math.Ray;
import com.jme3.math.Vector2f;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.simsilica.lemur.Panel;

import java.util.stream.StreamSupport;

/**
 * Tells whether the mouse is over a panel. The wheel is meant for the panel then, but Lemur reports it to the view
 * behind as well.
 */
public final class PanelUnderCursor {
	// in front of all panels
	private static final float NEAREST = 1000f;

	private final SimpleApplication app;

	public PanelUnderCursor(Application app) {
		this.app = (SimpleApplication) app;
	}

	public boolean isPresent() {
		Vector2f cursor = app.getInputManager().getCursorPosition();
		CollisionResults hits = new CollisionResults();
		app.getGuiNode().collideWith(new Ray(new Vector3f(cursor.x, cursor.y, NEAREST), Vector3f.UNIT_Z.negate()), hits);
		return StreamSupport.stream(hits.spliterator(), false).map(CollisionResult::getGeometry).anyMatch(this::isPartOfPanel);
	}

	/**
	 * The engine's statistics are no panel.
	 */
	private boolean isPartOfPanel(Spatial spatial) {
		Node parent = spatial.getParent();
		return spatial instanceof Panel || parent != null && isPartOfPanel(parent);
	}
}
