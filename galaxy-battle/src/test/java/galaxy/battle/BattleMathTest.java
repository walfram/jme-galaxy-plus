package galaxy.battle;

import galaxy.Race;
import galaxy.ship.*;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

public class BattleMathTest {

	private final ShipType sample = new ShipType("sample", new Engines(10.0), new Weapons(1, 10.0), new Shields(10.0));

	private final Race race = mock(Race.class);

	@Test
	void test_sample_ship_defence() {
		ShipGroup group = new ShipGroup(race, sample, 32);

		assertEquals(3.21, group.defenceValue());

		NormalizedDefence normalizedDefence = new NormalizedDefence(group);
		assertEquals(3.21, normalizedDefence.value());
	}

}
