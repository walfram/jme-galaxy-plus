package galaxy.plus.widgets;

import com.simsilica.lemur.Axis;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.FillMode;
import com.simsilica.lemur.Label;
import com.simsilica.lemur.component.SpringGridLayout;
import com.simsilica.lemur.style.ElementId;

/**
 * A panel with a title, and its content below.
 */
public class Window extends Container {

	// adding children is safe here: no subclass overrides that
	@SuppressWarnings("this-escape")
	public Window(String title) {
		super(new SpringGridLayout(Axis.Y, Axis.X, FillMode.None, FillMode.Even), new ElementId("window.container"));
		addChild(new Label(title, new ElementId("title.label")));
	}
}
