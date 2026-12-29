package galaxy.plus.settings;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import shared.jme.theme.GalaxyTheme;

/**
 * What a player can choose about the program. It is the same for all their games.
 *
 * @param showsGrid       with the arrows along the axes
 * @param showsStatistics of the engine, such as frames per second
 */
public record PlayerSettings(GalaxyTheme theme, boolean showsGrid, boolean showsStatistics) {

	/**
	 * Those of a player who hasn't chosen anything yet.
	 */
	public PlayerSettings() {
		this(GalaxyTheme.DARK, true, true);
	}

	/**
	 * What the file doesn't mention is as if the player hadn't chosen it.
	 *
	 * @throws IllegalArgumentException if there is no such theme
	 */
	PlayerSettings(JsonNode src) {
		this(src, new PlayerSettings());
	}

	private PlayerSettings(JsonNode src, PlayerSettings others) {
		this(
				GalaxyTheme.valueOf(src.path("theme").asText(others.theme.name())),
				src.path("grid").asBoolean(others.showsGrid),
				src.path("statistics").asBoolean(others.showsStatistics)
		);
	}

	public PlayerSettings withTheme(GalaxyTheme other) {
		return new PlayerSettings(other, showsGrid, showsStatistics);
	}

	public PlayerSettings withGrid(boolean isShown) {
		return new PlayerSettings(theme, isShown, showsStatistics);
	}

	public PlayerSettings withStatistics(boolean areShown) {
		return new PlayerSettings(theme, showsGrid, areShown);
	}

	void serializeTo(ObjectNode target) {
		target.put("theme", theme.name());
		target.put("grid", showsGrid);
		target.put("statistics", showsStatistics);
	}
}
