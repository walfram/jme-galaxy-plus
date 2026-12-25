package shared.jme.theme;

import com.jme3.app.SimpleApplication;
import com.jme3.math.ColorRGBA;
import com.jme3.system.AppSettings;
import com.simsilica.lemur.Panel;
import shared.jme.InitLemurState;

/**
 * Shows both themes side by side. Start it with {@code ./gradlew :jme-shared:themeDemo}.
 */
public class ThemeDemo extends SimpleApplication {

	public static void main(String[] args) {
		AppSettings settings = new AppSettings(true);
		settings.setTitle("Galaxy themes");
		settings.setResolution(1280, 800);
		ThemeDemo demo = new ThemeDemo();
		demo.setSettings(settings);
		demo.setShowSettings(false);
		demo.start();
	}

	public ThemeDemo() {
		super(new InitLemurState());
	}

	@Override
	public void simpleInitApp() {
		viewPort.setBackgroundColor(new ColorRGBA(0.02f, 0.03f, 0.07f, 1));
	}

	@Override
	public void simpleUpdate(float tpf) {
		// Lemur is ready only after the app states have been initialized
		if (guiNode.getQuantity() == 0) {
			show(GalaxyTheme.DARK, 20);
			show(GalaxyTheme.LIGHT, 660);
		}
	}

	private void show(GalaxyTheme theme, float x) {
		ThemeSample sample = new ThemeSample(theme);
		place(sample.window(), x, 780);
		place(sample.messageBox(), x, 180);
	}

	private void place(Panel panel, float x, float y) {
		panel.setLocalTranslation(x, y, 0);
		guiNode.attachChild(panel);
	}
}
