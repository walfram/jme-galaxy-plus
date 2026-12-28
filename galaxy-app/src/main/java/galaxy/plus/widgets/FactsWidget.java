package galaxy.plus.widgets;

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
 * Names on the left, and their values on the right.
 */
public final class FactsWidget extends Container {

	public FactsWidget(List<Fact> facts) {
		super(new SpringGridLayout(Axis.Y, Axis.X, FillMode.None, FillMode.Last));
		facts.forEach(fact -> {
			addChild(new Label(fact.name(), new ElementId("dim.label")));
			addChild(new Label(fact.value()), 1).setTextHAlignment(HAlignment.Right);
		});
	}
}
