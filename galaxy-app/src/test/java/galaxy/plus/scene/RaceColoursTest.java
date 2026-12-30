package galaxy.plus.scene;

import galaxy.plus.game.GameOptions;
import galaxy.plus.game.GeneratedGame;
import galaxy.plus.snapshot.GalaxySnapshot;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RaceColoursTest {

	@Test
	void should_differ_for_all_races_of_the_largest_game() {
		GeneratedGame generated = new GeneratedGame(new GameOptions(GeneratedGame.MOST_RACES, 3), 1);
		GalaxySnapshot galaxy = new GalaxySnapshot(generated.start(), generated.player());
		RaceColours colours = new RaceColours(galaxy.races());

		assertEquals(GeneratedGame.MOST_RACES, galaxy.races().stream().map(race -> colours.of(Optional.of(race))).distinct().count());
	}
}
