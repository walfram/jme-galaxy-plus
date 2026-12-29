package galaxy.plus.game;

import galaxy.plus.menu.GameOptions;
import galaxy.plus.snapshot.GalaxySnapshot;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeneratedGameTest {

	@Test
	void should_follow_the_options() {
		GalaxySnapshot galaxy = view(new GeneratedGame(new GameOptions(4, 7), 1));

		assertEquals(4, galaxy.races().size());
		assertEquals(28, galaxy.planets().size());
		assertTrue(galaxy.races().contains(galaxy.player()));
		assertEquals(1000.0, galaxy.home().orElseThrow().apparentSize());
		assertEquals(3, galaxy.planets().stream().filter(planet -> planet.belongsTo(galaxy.player())).count());
	}

	@Test
	void should_depend_on_the_seed_only() {
		GameOptions options = new GameOptions(2, 5);

		assertEquals(view(new GeneratedGame(options, 3)), view(new GeneratedGame(options, 3)));
	}

	@Test
	void should_refuse_more_races_than_names() {
		assertThrows(IllegalArgumentException.class, () -> new GeneratedGame(new GameOptions(11, 3), 1).start());
	}

	private GalaxySnapshot view(GeneratedGame generated) {
		return new GalaxySnapshot(generated.start(), generated.player());
	}
}
