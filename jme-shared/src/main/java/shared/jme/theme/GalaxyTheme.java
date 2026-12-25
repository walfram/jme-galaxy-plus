package shared.jme.theme;

import com.simsilica.lemur.GuiGlobals;
import com.simsilica.lemur.style.BaseStyles;

/**
 * The looks of the user interface. Lemur must be initialized before a theme is used.
 */
public enum GalaxyTheme {

	DARK("galaxy-dark"),
	LIGHT("galaxy-light");

	private static final String RESOURCE = "themes/galaxy/galaxy.groovy";

	private final String style;

	GalaxyTheme(String style) {
		this.style = style;
	}

	/**
	 * Loads both themes, and makes this one the default for elements created from now on.
	 */
	public void load() {
		BaseStyles.loadStyleResources(RESOURCE);
		use();
	}

	/**
	 * Makes this theme the default. Elements that already exist keep their look, so build the screen again.
	 */
	public void use() {
		GuiGlobals.getInstance().getStyles().setDefaultStyle(style);
	}

	/**
	 * The name of the Lemur style, for elements that need another theme than the default.
	 */
	public String style() {
		return style;
	}
}
