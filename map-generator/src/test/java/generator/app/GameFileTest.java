package generator.app;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.context.GameContext;
import galaxy.context.JsonGameContext;
import galaxy.victory.AllianceVictory;
import galaxy.victory.RequiredShare;
import generator.NewGame;
import generator.classic.ClassicGeneratedPlanets;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GameFileTest {

	private final ObjectMapper mapper = new ObjectMapper();
	private final GameContext game = new NewGame(List.of("Red", "Žalia"), new ClassicGeneratedPlanets(2, 5, 7),
			new AllianceVictory(new RequiredShare(2.0 / 3.0))).start();

	@TempDir
	Path dir;

	@Test
	void saved_game_should_load_with_the_same_content() throws IOException {
		Path path = dir.resolve("games/first/game.json");

		new GameFile(path).create(game);
		JsonNode saved = mapper.readTree(path.toFile());

		assertEquals(json(game), json(new JsonGameContext(saved).parse()));
	}

	@Test
	void should_never_overwrite_a_file() throws IOException {
		Path path = Files.writeString(dir.resolve("game.json"), "a game in progress");

		assertThrows(FileAlreadyExistsException.class, () -> new GameFile(path).create(game));
		assertEquals("a game in progress", Files.readString(path));
	}

	private String json(GameContext context) {
		ObjectNode json = mapper.createObjectNode();
		context.serializeTo(json);
		return json.toString();
	}
}
