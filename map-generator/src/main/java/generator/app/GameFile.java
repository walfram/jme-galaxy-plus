package generator.app;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.context.GameContext;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

/**
 * The file a new game is saved to, in the form {@link galaxy.context.JsonGameContext} reads.
 */
public final class GameFile {
	private final Path path;

	public GameFile(Path path) {
		this.path = path.toAbsolutePath().normalize();
	}

	/**
	 * Creates the file, and its folder if needed. Never overwrites a file, which could be a game in progress.
	 *
	 * @throws FileAlreadyExistsException if there is such a file already
	 */
	public void create(GameContext game) throws IOException {
		ObjectMapper mapper = new ObjectMapper();
		ObjectNode json = mapper.createObjectNode();
		game.serializeTo(json);

		if (path.getParent() != null) {
			Files.createDirectories(path.getParent());
		}
		Files.writeString(path, mapper.writerWithDefaultPrettyPrinter().writeValueAsString(json),
				StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
	}

	@Override
	public String toString() {
		return path.toString();
	}
}
