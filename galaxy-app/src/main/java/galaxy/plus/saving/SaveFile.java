package galaxy.plus.saving;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Optional;
import java.util.stream.IntStream;

/**
 * Keeps a game in a JSON file. It is written under another name first and only then takes the place of the old one, so
 * there is a whole game in the file even if the computer goes off halfway.
 */
public final class SaveFile implements SaveSlot {
	private static final Logger logger = LoggerFactory.getLogger(SaveFile.class);
	private static final String ENDING = ".json";

	private final Path folder;
	private final String name;
	private final ObjectMapper json = new ObjectMapper();

	/**
	 * @param folder made when it is needed
	 * @param name   of the file, without an ending
	 */
	public SaveFile(Path folder, String name) {
		this.folder = folder;
		this.name = name;
	}

	@Override
	public void write(PlayedGame game) {
		ObjectNode content = json.createObjectNode();
		game.serializeTo(content);
		try {
			Files.createDirectories(folder);
			Path unfinished = folder.resolve(name + ".tmp");
			Files.write(unfinished, json.writeValueAsBytes(content), StandardOpenOption.CREATE,
					StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE, StandardOpenOption.SYNC);
			Files.move(unfinished, file(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException problem) {
			throw new UncheckedIOException(problem);
		}
	}

	/**
	 * A file that can't be used is put aside under another name, so that no later save replaces it.
	 */
	@Override
	public Optional<PlayedGame> read() {
		if (!Files.exists(file())) {
			return Optional.empty();
		}
		try {
			return Optional.of(new PlayedGame(json.readTree(file().toFile())));
		} catch (NewerFormat problem) {
			logger.warn("{} can't be used: {}", file(), problem.getMessage());
			throw new UnreadableSave("Your saved game comes from a newer version", putAside("newer"), problem);
		} catch (IOException | RuntimeException problem) {
			// a damaged file can go wrong in any way, and none of them may keep the game from starting
			logger.error("{} can't be read", file(), problem);
			throw new UnreadableSave("Your saved game can't be read", putAside("broken"), problem);
		}
	}

	/**
	 * @param why goes into the new name of the file
	 */
	private Optional<String> putAside(String why) {
		Path free = IntStream.iterate(1, number -> number + 1)
				.mapToObj(number -> folder.resolve(name + "-" + why + (number == 1 ? "" : "-" + number) + ENDING))
				.filter(path -> !Files.exists(path))
				.findFirst().orElseThrow();
		try {
			Files.move(file(), free);
			return Optional.of(free.getFileName().toString());
		} catch (IOException problem) {
			logger.error("{} can't be put aside", file(), problem);
			return Optional.empty();
		}
	}

	private Path file() {
		return folder.resolve(name + ENDING);
	}
}
