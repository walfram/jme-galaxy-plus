package galaxy.plus.saving;

import galaxy.plus.game.GameOptions;
import galaxy.plus.game.GeneratedGame;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SaveFileTest {
	private final PlayedGame small = game(2);
	private final PlayedGame large = game(4);

	@TempDir
	private Path temporary;
	private Path folder;
	private SaveFile file;

	private PlayedGame game(int races) {
		GeneratedGame generated = new GeneratedGame(new GameOptions(races, 5), 1);
		return new PlayedGame(generated.start(), generated.player());
	}

	@BeforeEach
	void useFolderThatIsNotThereYet() {
		folder = temporary.resolve("saves");
		file = new SaveFile(folder, "game");
	}

	@Test
	void should_have_nothing_at_first() {
		assertTrue(file.read().isEmpty());
	}

	@Test
	void should_read_what_was_written_last() throws IOException {
		file.write(large);
		file.write(small);

		PlayedGame read = file.read().orElseThrow();
		assertEquals(0, read.turn());
		assertEquals(small.player(), read.player());
		assertEquals(small.races(), read.races());
		assertEquals(List.of("game.json"), files());
	}

	@ParameterizedTest
	@ValueSource(strings = {"", "{", "[]", "{\"format\": 1}", "{\"format\": \"1\"}", "{\"format\": 0, \"player\": \"Red\"}"})
	void should_put_aside_what_it_cannot_read(String content) throws IOException {
		Files.createDirectories(folder);
		Files.writeString(folder.resolve("game.json"), content);

		assertEquals(Optional.of("game-broken.json"), assertThrows(UnreadableSave.class, file::read).keptAs());
		assertEquals(content, Files.readString(folder.resolve("game-broken.json")));
		assertTrue(file.read().isEmpty());
	}

	@Test
	void should_put_aside_a_game_from_a_newer_version() throws IOException {
		String content = "{\"format\": 2, \"player\": \"Red\"}";
		Files.createDirectories(folder);
		Files.writeString(folder.resolve("game.json"), content);

		UnreadableSave problem = assertThrows(UnreadableSave.class, file::read);

		assertEquals(
				Optional.of("Your saved game comes from a newer version, so you can't continue it. The file was kept as game-newer.json."),
				new StartOffer(problem).problem()
		);
		assertEquals(content, Files.readString(folder.resolve("game-newer.json")));
		assertTrue(file.read().isEmpty());
	}

	@Test
	void should_keep_all_broken_files() throws IOException {
		Files.createDirectories(folder);
		for (String content : List.of("first", "second")) {
			Files.writeString(folder.resolve("game.json"), content);
			assertThrows(UnreadableSave.class, file::read);
		}

		assertEquals("first", Files.readString(folder.resolve("game-broken.json")));
		assertEquals("second", Files.readString(folder.resolve("game-broken-2.json")));
	}

	@Test
	void should_refuse_a_file_cut_off_anywhere() throws IOException {
		file.write(small);
		String whole = Files.readString(folder.resolve("game.json"));

		for (int part = 1; part < 10; part++) {
			Files.writeString(folder.resolve("game.json"), whole.substring(0, whole.length() * part / 10));
			assertThrows(UnreadableSave.class, file::read);
		}
	}

	@Test
	void failed_write_should_say_so() throws IOException {
		// a file where the folder should be
		Files.writeString(folder, "in the way");

		assertThrows(UncheckedIOException.class, () -> file.write(small));
	}

	@Test
	void failed_write_should_keep_the_game_before() throws IOException {
		file.write(small);
		// a folder where the unfinished file should be
		Files.createDirectory(folder.resolve("game.tmp"));

		assertThrows(UncheckedIOException.class, () -> file.write(large));
		assertEquals(small.races(), file.read().orElseThrow().races());
	}

	private List<String> files() throws IOException {
		try (Stream<Path> found = Files.list(folder)) {
			return found.map(path -> path.getFileName().toString()).toList();
		}
	}
}
