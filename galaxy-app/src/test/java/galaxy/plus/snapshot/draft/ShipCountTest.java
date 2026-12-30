package galaxy.plus.snapshot.draft;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ShipCountTest {

	@Test
	void should_accept_as_many_as_there_are() {
		assertEquals(Optional.of(5), new ShipCount(5).number());
		assertEquals(Optional.of(3), new ShipCount(" 3 ", 5).number());
		for (String wrong : List.of("", "0", "6", "-1", "2.5", "many", "99999999999")) {
			assertEquals(Optional.empty(), new ShipCount(wrong, 5).number(), wrong);
		}
	}

	@Test
	void should_stop_at_one_and_at_all() {
		assertEquals("4", new ShipCount(5).changed(-1).text());
		assertEquals("5", new ShipCount(5).changed(1).text());
		assertEquals("1", new ShipCount("1", 5).changed(-1).text());
		assertEquals("4", new ShipCount("many", 5).changed(-1).text());
	}
}
