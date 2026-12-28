package galaxy.plus.widgets;

import com.jme3.math.Vector3f;
import com.simsilica.lemur.Axis;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.FillMode;
import com.simsilica.lemur.HAlignment;
import com.simsilica.lemur.Label;
import com.simsilica.lemur.component.SpringGridLayout;
import com.simsilica.lemur.style.ElementId;
import galaxy.plus.snapshot.Fact;

import java.util.List;

/**
 * Names on the left, and their values on the right. It is only wider than usual when a line needs that.
 */
public final class FactsWidget extends Container {
	private static final float USUAL_WIDTH = 260f;
	// between a name and its value, in the longest line
	private static final float GAP = 16f;

	public FactsWidget() {
		super(new SpringGridLayout(Axis.Y, Axis.X, FillMode.None, FillMode.Last));
	}

	public void show(List<Fact> facts) {
		clearChildren();
		facts.forEach(fact -> {
			addChild(new Label(fact.name(), new ElementId("dim.label")));
			addChild(new Label(fact.value()), 1).setTextHAlignment(HAlignment.Right);
		});
		// forgets the size it had with the facts before
		setPreferredSize(null);
		Vector3f needed = getPreferredSize();
		setPreferredSize(new Vector3f(Math.max(USUAL_WIDTH, needed.x + GAP), needed.y, 0f));
	}
}
