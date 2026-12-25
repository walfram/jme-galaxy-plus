package shared.jme.theme;

import com.jme3.app.SimpleApplication;
import com.jme3.math.ColorRGBA;
import com.jme3.system.JmeContext;
import com.simsilica.lemur.Button;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.GuiGlobals;
import com.simsilica.lemur.component.ColoredComponent;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GalaxyThemeTest {

	private static final SimpleApplication APPLICATION = new SimpleApplication() {
		@Override
		public void simpleInitApp() {
			GuiGlobals.initialize(this);
		}
	};

	@BeforeAll
	static void startWithoutWindow() throws Exception {
		APPLICATION.start(JmeContext.Type.Headless);
		// Runs only after the application has been initialized.
		// The result can't be null: the engine would report a timeout.
		APPLICATION.enqueue(() -> {
			GalaxyTheme.DARK.load();
			return true;
		}).get(30, TimeUnit.SECONDS);
	}

	@AfterAll
	static void stop() {
		APPLICATION.stop(true);
	}

	@ParameterizedTest
	@EnumSource
	void everyElementCanBeCreated(GalaxyTheme theme) {
		ThemeSample sample = new ThemeSample(theme);

		assertTrue(sample.window().getPreferredSize().x > 0);
		assertTrue(sample.messageBox().getPreferredSize().x > 0);
	}

	@Test
	void themesDiffer() {
		assertNotEquals(tint(new Button("dark", GalaxyTheme.DARK.style())), tint(new Button("light", GalaxyTheme.LIGHT.style())));
	}

	@Test
	void newElementsUseTheChosenTheme() {
		GalaxyTheme.LIGHT.use();
		assertEquals(tint(new Button("light", GalaxyTheme.LIGHT.style())), tint(new Button("default")));

		GalaxyTheme.DARK.use();
		assertEquals(tint(new Button("dark", GalaxyTheme.DARK.style())), tint(new Button("default")));
	}

	@ParameterizedTest
	@EnumSource
	void pressedButtonKeepsItsOwnColourAndSize(GalaxyTheme theme) {
		PressableButton button = new PressableButton(theme);
		((ColoredComponent) button.getBackground()).setColor(ColorRGBA.Red.clone());
		var size = button.getPreferredSize();

		button.press();
		assertNotEquals(ColorRGBA.Red, tint(button));
		assertEquals(size, button.getPreferredSize());

		button.release();
		assertEquals(ColorRGBA.Red, tint(button));
	}

	@Test
	void disabledButtonIsFaded() {
		Button button = new Button("Disabled", GalaxyTheme.DARK.style());

		button.setEnabled(false);
		assertTrue(button.getAlpha() < 1);

		button.setEnabled(true);
		assertEquals(1, button.getAlpha());
	}

	@Test
	void plainContainerHasNoBackground() {
		assertNull(new Container(GalaxyTheme.DARK.style()).getBackground());
	}

	private ColorRGBA tint(Button button) {
		return ((ColoredComponent) button.getBackground()).getColor();
	}

	private static final class PressableButton extends Button {

		private PressableButton(GalaxyTheme theme) {
			super("Press", theme.style());
		}

		private void press() {
			setPressed(true);
		}

		private void release() {
			setPressed(false);
		}
	}
}
