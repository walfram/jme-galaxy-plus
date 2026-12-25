package shared.jme.theme;

import com.simsilica.lemur.ActionButton;
import com.simsilica.lemur.Axis;
import com.simsilica.lemur.Button;
import com.simsilica.lemur.Checkbox;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.DefaultRangedValueModel;
import com.simsilica.lemur.EmptyAction;
import com.simsilica.lemur.Label;
import com.simsilica.lemur.ListBox;
import com.simsilica.lemur.OptionPanel;
import com.simsilica.lemur.Panel;
import com.simsilica.lemur.ProgressBar;
import com.simsilica.lemur.RollupPanel;
import com.simsilica.lemur.Selector;
import com.simsilica.lemur.SequenceModels;
import com.simsilica.lemur.Slider;
import com.simsilica.lemur.Spinner;
import com.simsilica.lemur.TabbedPanel;
import com.simsilica.lemur.TextField;
import com.simsilica.lemur.component.SpringGridLayout;
import com.simsilica.lemur.core.VersionedList;
import com.simsilica.lemur.style.ElementId;

import java.util.List;

/**
 * A window with one of each element that the themes cover.
 */
final class ThemeSample {

	private final String style;

	ThemeSample(GalaxyTheme theme) {
		this.style = theme.style();
	}

	Panel window() {
		Container window = new Container(new ElementId("window.container"), style);
		window.addChild(new Label("Planet report: " + style, new ElementId("title.label"), style));
		Container columns = window.addChild(row());
		columns.addChild(controls());
		columns.addChild(lists());
		return window;
	}

	Panel messageBox() {
		return new OptionPanel("End turn?", "Two planets have no production.", style,
				new EmptyAction("End turn"), new EmptyAction("Cancel"));
	}

	private Container controls() {
		Container column = new Container(style);
		column.addChild(new Label("Normal text", style));
		column.addChild(new Label("Dim text", new ElementId("dim.label"), style));
		column.addChild(new TextField("Text field", style));

		Container buttons = column.addChild(row());
		buttons.addChild(new Button("Button", style));
		buttons.addChild(new ActionButton(new EmptyAction("Action"), style));
		buttons.addChild(new Button("Disabled", style)).setEnabled(false);

		column.addChild(new Checkbox("Checked", style)).setChecked(true);
		column.addChild(new Checkbox("Not checked", style));
		column.addChild(new Slider(new DefaultRangedValueModel(0, 100, 40), Axis.X, style));

		column.addChild(progress("progress", 60));
		column.addChild(progress("green.progress", 100));
		column.addChild(progress("yellow.progress", 25));
		column.addChild(progress("red.progress", 1));
		return column;
	}

	private Container lists() {
		Container column = new Container(style);
		ListBox<String> planets = column.addChild(new ListBox<>(planets(), style));
		planets.setVisibleItems(4);
		planets.getSelectionModel().setSelection(1);

		column.addChild(new Selector<>(planets(), style));
		column.addChild(new Spinner<>(SequenceModels.rangedSequence(new DefaultRangedValueModel(0, 10, 3), 1, 1), style));

		TabbedPanel tabs = column.addChild(new TabbedPanel(style));
		tabs.addTab("Ships", new Label("Three ship groups", style));
		tabs.addTab("Cargo", new Label("No cargo", style));

		column.addChild(new RollupPanel("Roll-up", new Label("Its contents", style), style));

		Container inset = column.addChild(new Container(new ElementId("inset.container"), style));
		inset.addChild(new Label("Inset container", style));
		return column;
	}

	private ProgressBar progress(String id, int percent) {
		ProgressBar result = new ProgressBar(new ElementId(id), style);
		result.setProgressPercent(percent / 100.0);
		result.setMessage(percent + "%");
		return result;
	}

	private Container row() {
		return new Container(new SpringGridLayout(Axis.X, Axis.Y), style);
	}

	private VersionedList<String> planets() {
		return new VersionedList<>(List.of("Aldebaran", "Bellatrix", "Capella", "Deneb", "Electra", "Fomalhaut"));
	}
}
