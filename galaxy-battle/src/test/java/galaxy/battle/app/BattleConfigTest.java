package galaxy.battle.app;

import galaxy.battle.report.ProtocolLevel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BattleConfigTest {

	@TempDir
	Path dir;

	@Test
	void bundled_defaults_are_valid() {
		BattleConfig config = BattleConfig.fromArgs();

		assertEquals(1337, config.seed());
		assertEquals(List.of("Red", "Green", "Blue", "Yellow"), config.races());
		assertEquals("system", config.fleetOf("Red").name());
		assertEquals("armed-drones", config.fleetOf("Blue").name());
		assertEquals("drones", config.fleetOf("Yellow").name());
		assertEquals(ProtocolLevel.HITS, config.protocol());
		assertTrue(config.reportFile().isEmpty());
		assertEquals(1, config.sources().size());
	}

	@Test
	void custom_races_replace_the_bundled_race_settings() throws IOException {
		BattleConfig config = load("""
				seed=42
				races=Ork, Elf-2 , Dwarf_3
				race.Elf-2.fleet=drones
				race.Ork.peace=Dwarf_3, Elf-2
				protocol=all
				report.file=out/battle.json
				""");

		assertEquals(42, config.seed());
		assertEquals(List.of("Ork", "Elf-2", "Dwarf_3"), config.races());
		assertEquals("system", config.fleetOf("Ork").name(), "falls back to the bundled fleet=system");
		assertEquals("drones", config.fleetOf("Elf-2").name());
		assertEquals(List.of("Dwarf_3", "Elf-2"), config.peaceOf("Ork"));
		assertEquals(List.of(), config.peaceOf("Elf-2"));
		assertEquals(ProtocolLevel.ALL, config.protocol());
		assertEquals(Path.of("out/battle.json"), config.reportFile().orElseThrow());
		assertEquals(2, config.sources().size());
	}

	@Test
	void fleet_seed_depends_only_on_seed_and_race() throws IOException {
		BattleConfig two = load("races=Red, Green");
		BattleConfig three = load("races=Red, Green, Blue");

		assertEquals(two.fleetSeed("Red"), three.fleetSeed("Red"));
		assertNotEquals(two.fleetSeed("Red"), two.fleetSeed("Green"));
	}

	@Test
	void mistakes_are_reported_clearly() {
		assertError("races must list at least 2", "races=Red");
		assertError("listed twice", "races=Red, Green, Red");
		assertError("may only contain", "races=Red, Dark Blue");
		assertError("Unknown fleet 'cruisers' for race Red; known fleets: system, drones, armed-drones",
				"races=Red, Green\nrace.Red.fleet=cruisers");
		assertError("race.Red.peace names Blue, which is not in races", "races=Red, Green\nrace.Red.peace=Blue");
		assertError("names the race itself", "races=Red, Green\nrace.Red.peace=Red");
		assertError("Key race.Blue.fleet is for race Blue, which is not in races", "races=Red, Green\nrace.Blue.fleet=system");
		assertError("Unknown key race.Red.flet", "races=Red, Green\nrace.Red.flet=system");
		assertError("seed must be a whole number", "seed=abc");
		assertError("protocol must be one of", "protocol=SOME");
		assertError("No fleet for race Red", "races=Red, Green\nfleet=");
	}

	@Test
	void missing_file_and_extra_arguments_fail() {
		assertThrows(IllegalArgumentException.class, () -> BattleConfig.fromArgs(dir.resolve("nope.properties").toString()));
		assertThrows(IllegalArgumentException.class, () -> BattleConfig.fromArgs("a", "b"));
	}

	private void assertError(String expected, String properties) {
		IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> load(properties));
		assertTrue(error.getMessage().contains(expected), "expected '%s' in '%s'".formatted(expected, error.getMessage()));
	}

	private BattleConfig load(String properties) throws IOException {
		Path file = Files.createTempFile(dir, "battle", ".properties");
		Files.writeString(file, properties);
		return BattleConfig.load(file);
	}
}
