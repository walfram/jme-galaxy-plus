package galaxy.plus.menu;

import com.jme3.math.Vector3f;
import com.simsilica.lemur.Button;
import com.simsilica.lemur.Checkbox;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.Label;
import galaxy.plus.settings.PlayerSettings;
import galaxy.plus.widgets.Window;
import shared.jme.theme.GalaxyTheme;

import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * The settings of the player. Each change counts at once. The theme in use can't be chosen again.
 */
public final class SettingsWidget extends Window {
	private static final float WIDTH = 280f;
	private static final float LABEL_WIDTH = 100f;
	private static final Map<GalaxyTheme, String> THEMES = Map.of(GalaxyTheme.DARK, "Dark", GalaxyTheme.LIGHT, "Light");

	/**
	 * @param problem  with the last change, if there was one
	 * @param onChange gets all settings, also those that stay the same
	 */
	public SettingsWidget(PlayerSettings settings, Optional<String> problem, Consumer<PlayerSettings> onChange, Runnable onBack) {
		super("Settings");
		Container themes = addChild(new Container());
		Label label = themes.addChild(new Label("Theme"));
		label.setPreferredSize(new Vector3f(LABEL_WIDTH, label.getPreferredSize().y, 0f));
		for (GalaxyTheme theme : GalaxyTheme.values()) {
			Button button = themes.addChild(new Button(THEMES.get(theme)), theme.ordinal() + 1);
			button.setEnabled(theme != settings.theme());
			button.addClickCommands(source -> onChange.accept(settings.withTheme(theme)));
		}

		add("Grid and arrows", settings.showsGrid()).addClickCommands(source -> onChange.accept(settings.withGrid(!settings.showsGrid())));
		add("Statistics of the engine", settings.showsStatistics())
				.addClickCommands(source -> onChange.accept(settings.withStatistics(!settings.showsStatistics())));
		problem.ifPresent(text -> addChild(new Label(text)).setMaxWidth(WIDTH));

		Button back = addChild(new Button("Back"));
		back.setPreferredSize(new Vector3f(WIDTH, back.getPreferredSize().y, 0f));
		back.addClickCommands(source -> onBack.run());
	}

	private Checkbox add(String text, boolean isOn) {
		Checkbox box = addChild(new Checkbox(text));
		box.setChecked(isOn);
		return box;
	}
}
