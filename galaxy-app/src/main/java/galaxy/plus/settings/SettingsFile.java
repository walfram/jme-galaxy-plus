package galaxy.plus.settings;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Keeps the settings of the player in a JSON file. They are quickly chosen again, so a damaged file is simply replaced
 * the next time.
 */
public final class SettingsFile {
	private static final Logger logger = LoggerFactory.getLogger(SettingsFile.class);

	private final Path file;
	private final ObjectMapper json = new ObjectMapper();

	/**
	 * @param file made when it is needed, with its folder
	 */
	public SettingsFile(Path file) {
		this.file = file;
	}

	/**
	 * The usual settings if there is no file yet, or if it can't be read.
	 */
	PlayerSettings read() {
		if (!Files.exists(file)) {
			return new PlayerSettings();
		}
		try {
			return new PlayerSettings(json.readTree(file.toFile()));
		} catch (IOException | IllegalArgumentException problem) {
			logger.error("{} can't be read, using the usual settings", file, problem);
			return new PlayerSettings();
		}
	}

	/**
	 * @throws UncheckedIOException if they can't be saved
	 */
	void write(PlayerSettings settings) {
		ObjectNode content = json.createObjectNode();
		settings.serializeTo(content);
		try {
			Files.createDirectories(file.toAbsolutePath().getParent());
			Files.write(file, json.writeValueAsBytes(content));
		} catch (IOException problem) {
			throw new UncheckedIOException(problem);
		}
	}
}
