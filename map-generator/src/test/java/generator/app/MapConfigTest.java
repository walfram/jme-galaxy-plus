package generator.app;

import galaxy.victory.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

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
	void should_read_races() throws IOException {
		assertEquals(10, MapConfig.load().races().size());
		assertEquals(List.of("Red", "Dark-Blue", "Žalia_2"), races("Red, Dark-Blue ,, Žalia_2"));
	}

	@Test
	void should_reject_bad_races() {
		assertThrows(IllegalArgumentException.class, () -> races(""));
		assertThrows(IllegalArgumentException.class, () -> races(" , "));
		assertThrows(IllegalArgumentException.class, () -> races("Red, Dark Blue"));
		assertThrows(IllegalArgumentException.class, () -> races("Red, Blue, Red"));
	}

	@Test
	void should_save_a_game_only_if_asked() throws IOException {
		assertTrue(MapConfig.load().gameFile().isEmpty());

		String file = MapConfig.load(write("game.properties", "game.file=games/one.json")).gameFile().orElseThrow().toString();
		assertEquals(Path.of("games/one.json").toAbsolutePath().toString(), file);
	}

	@Test
	void should_read_how_a_game_is_won() throws IOException {
		assertInstanceOf(AllianceVictory.class, MapConfig.load().victory());
		assertInstanceOf(AllianceVictory.class, victory("victory.winners=alliance"));
		assertInstanceOf(SingleVictory.class, victory("victory.winners=single"));
		assertInstanceOf(ElectedVictory.class, victory("victory.winners=elected\nvictory.share=0.5"));
		assertInstanceOf(NoVictory.class, victory("victory.winners=none"));
	}

	@Test
	void should_reject_a_bad_victory() {
		assertThrows(IllegalArgumentException.class, () -> victory("victory.winners=strongest"));
		assertThrows(IllegalArgumentException.class, () -> victory("victory.winners="));
		assertThrows(IllegalArgumentException.class, () -> victory("victory.share=1.5"));

		IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> victory("victory.share=2/3"));
		assertTrue(e.getMessage().contains("victory.share"));
	}

	private VictoryCondition victory(String settings) throws IOException {
		return MapConfig.load(write("victory.properties", settings)).victory();
	}

	private List<String> races(String names) throws IOException {
		return MapConfig.load(write("races.properties", "races=" + names)).races();
	}

	@Test
	void should_reject_more_than_one_argument() {
		assertThrows(IllegalArgumentException.class, () -> MapConfig.fromArgs("a.properties", "b.properties"));
	}

	private Path write(String name, String content) throws IOException {
		return Files.writeString(dir.resolve(name), content);
	}
}
