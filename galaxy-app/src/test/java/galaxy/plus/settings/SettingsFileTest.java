package galaxy.plus.settings;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import shared.jme.theme.GalaxyTheme;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SettingsFileTest {
	@TempDir
	private Path folder;

	@Test
	void should_keep_what_the_player_chose() {
		Path path = folder.resolve("new").resolve("settings.json");
		assertEquals(new PlayerSettings(), new SettingsFile(path).read());

		PlayerSettings chosen = new PlayerSettings(GalaxyTheme.LIGHT, false, true);
		new SettingsFile(path).write(chosen);
		assertEquals(chosen, new SettingsFile(path).read());

		new SettingsFile(path).write(chosen.withStatistics(false));
		assertEquals(new PlayerSettings(GalaxyTheme.LIGHT, false, false), new SettingsFile(path).read());
	}

	@ParameterizedTest
	@ValueSource(strings = {"", "{", "[]", "{\"theme\": \"PINK\"}"})
	void should_start_with_the_usual_settings_if_the_file_is_damaged(String content) throws IOException {
		Path path = Files.writeString(folder.resolve("settings.json"), content);
		assertEquals(new PlayerSettings(), new SettingsFile(path).read());
	}

	@Test
	void should_only_replace_what_the_file_mentions() throws IOException {
		Path path = Files.writeString(folder.resolve("settings.json"), "{\"grid\": false}");
		assertEquals(new PlayerSettings().withGrid(false), new SettingsFile(path).read());
	}

	@Test
	void should_refuse_to_lose_settings_silently() throws IOException {
		Path path = Files.createDirectory(folder.resolve("settings.json"));
		assertThrows(UncheckedIOException.class, () -> new SettingsFile(path).write(new PlayerSettings()));
	}
}
