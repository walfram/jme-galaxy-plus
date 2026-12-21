package generator.app;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

public class MapConfigTest {

	@TempDir
	Path dir;

	@Test
	void should_use_bundled_defaults_without_arguments() {
		MapConfig config = MapConfig.fromArgs();

		assertEquals(1337L, config.seed());
		assertEquals(1, config.sources().size());
	}

	@Test
	void should_lay_custom_file_over_defaults() throws IOException {
		Path file = write("my-galaxy.properties", "seed=42\n");

		MapConfig config = MapConfig.fromArgs(file.toString());

		assertEquals(42L, config.seed());
		assertEquals(2, config.sources().size());
	}

	@Test
	void should_keep_default_for_keys_missing_from_custom_file() throws IOException {
		Path file = write("test.properties", "# nothing set here\n");

		assertEquals(1337L, MapConfig.fromArgs(file.toString()).seed());
	}

	@Test
	void should_accept_any_long_seed() throws IOException {
		assertEquals(Long.MIN_VALUE, MapConfig.load(write("a.properties", "seed=" + Long.MIN_VALUE)).seed());
		assertEquals(Long.MAX_VALUE, MapConfig.load(write("b.properties", "seed = " + Long.MAX_VALUE + " ")).seed());
	}

	@Test
	void should_reject_missing_file() {
		assertThrows(IllegalArgumentException.class, () -> MapConfig.fromArgs(dir.resolve("absent.properties").toString()));
	}

	@Test
	void should_reject_seed_that_is_not_a_long() throws IOException {
		MapConfig config = MapConfig.load(write("bad.properties", "seed=abc"));

		IllegalArgumentException e = assertThrows(IllegalArgumentException.class, config::seed);
		assertTrue(e.getMessage().contains("abc"));
	}

	@Test
	void should_reject_empty_seed() throws IOException {
		assertThrows(IllegalArgumentException.class, () -> MapConfig.load(write("empty.properties", "seed=")).seed());
	}

	@Test
	void should_read_map_width() throws IOException {
		assertEquals(100, MapConfig.fromArgs().mapWidth());
		assertEquals(60, MapConfig.load(write("w.properties", "map.width=60")).mapWidth());
	}

	@Test
	void should_reject_bad_map_width() throws IOException {
		assertThrows(IllegalArgumentException.class, () -> MapConfig.load(write("w1.properties", "map.width=wide")).mapWidth());
		assertThrows(IllegalArgumentException.class, () -> MapConfig.load(write("w2.properties", "map.width=5")).mapWidth());
	}

	@Test
	void should_reject_more_than_one_argument() {
		assertThrows(IllegalArgumentException.class, () -> MapConfig.fromArgs("a.properties", "b.properties"));
	}

	private Path write(String name, String content) throws IOException {
		return Files.writeString(dir.resolve(name), content);
	}
}
