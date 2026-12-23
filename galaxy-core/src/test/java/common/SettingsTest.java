package common;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SettingsTest {

	private final Settings defaults = new Settings(Map.of("seed", "1", "race.Red.fleet", "drones"), List.of("defaults"));

	@Test
	void should_let_the_top_layer_win() {
		Settings merged = defaults.overlaidWith(new Settings(Map.of("seed", "2", "width", "60"), List.of("mine")));

		assertEquals("2", merged.required("seed"));
		assertEquals("60", merged.required("width"));
		assertEquals("drones", merged.required("race.Red.fleet"));
		assertEquals(List.of("defaults", "mine"), merged.sources());
		assertEquals("1", defaults.required("seed"), "the lower layer itself doesn't change");
	}

	@Test
	void should_drop_keys_by_prefix() {
		assertEquals(Set.of("seed"), defaults.without("race.").keys());
	}

	@Test
	void should_treat_blank_values_as_missing() {
		Settings settings = new Settings(Map.of("blank", "  ", "padded", " x "), List.of());

		assertEquals(Optional.empty(), settings.value("blank"));
		assertEquals(Optional.empty(), settings.value("absent"));
		assertEquals(Optional.of("x"), settings.value("padded"));
		IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> settings.required("blank"));
		assertEquals("blank is not set", e.getMessage());
	}

	@Test
	void should_read_file(@TempDir Path dir) throws IOException {
		Path file = Files.writeString(dir.resolve("my.properties"), "name=Zoë\n");

		assertEquals("Zoë", Settings.file(file).required("name"));
		assertEquals(List.of(file.toAbsolutePath().normalize().toString()), Settings.file(file).sources());
		assertThrows(IllegalArgumentException.class, () -> Settings.file(dir.resolve("absent.properties")));
	}

	@Test
	void should_report_missing_bundled_file() {
		assertThrows(IllegalStateException.class, () -> Settings.bundled("absent.properties"));
	}
}
